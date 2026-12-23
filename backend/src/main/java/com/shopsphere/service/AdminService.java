package com.shopsphere.service;

import com.shopsphere.entity.Coupon;
import com.shopsphere.entity.Inventory;
import com.shopsphere.entity.User;
import com.shopsphere.exception.BadRequestException;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.repository.*;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final CouponRepository couponRepository;
    private final AuditService auditService;

    public AdminService(UserRepository userRepository,
                        ProductRepository productRepository,
                        OrderRepository orderRepository,
                        InventoryRepository inventoryRepository,
                        CouponRepository couponRepository,
                        AuditService auditService) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.inventoryRepository = inventoryRepository;
        this.couponRepository = couponRepository;
        this.auditService = auditService;
    }

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalProducts", productRepository.count());
        stats.put("totalOrders", orderRepository.count());
        stats.put("totalRevenue", orderRepository.calculateTotalRevenue());
        stats.put("lowStockCount", inventoryRepository.findLowStockItems().size());
        return stats;
    }

    public List<Map<String, Object>> getAllUsers() {
        return userRepository.findAll().stream().map(u -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("fullName", u.getFullName());
            m.put("email", u.getEmail());
            m.put("phone", u.getPhone());
            m.put("active", u.isActive());
            m.put("roles", u.getRoles().stream().map(r -> r.getName()).toList());
            m.put("createdAt", u.getCreatedAt());
            return m;
        }).toList();
    }

    public List<Map<String, Object>> getInventoryOverview() {
        return inventoryRepository.findAll().stream().map(inv -> {
            Map<String, Object> m = new HashMap<>();
            m.put("inventoryId", inv.getId());
            m.put("productId", inv.getProduct().getId());
            m.put("productName", inv.getProduct().getName());
            m.put("sku", inv.getProduct().getSku());
            m.put("stockQuantity", inv.getStockQuantity());
            m.put("lowStockThreshold", inv.getLowStockThreshold());
            m.put("lowStock", inv.getStockQuantity() <= inv.getLowStockThreshold());
            return m;
        }).toList();
    }

    @Transactional
    @CacheEvict(value = "productDetails", key = "#productId")
    public Map<String, Object> updateStock(Long productId, int quantity, String adminEmail) {
        if (quantity < 0) {
            throw new BadRequestException("Stock quantity cannot be negative");
        }
        Inventory inv = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for product " + productId));
        inv.setStockQuantity(quantity);
        inventoryRepository.save(inv);
        auditService.record(adminEmail, "UPDATE_STOCK", "INVENTORY", productId.toString(), "New stock: " + quantity);
        return Map.of("productId", productId, "stockQuantity", inv.getStockQuantity());
    }

    public Coupon createCoupon(Coupon coupon, String adminEmail) {
        if (couponRepository.findByCodeIgnoreCase(coupon.getCode()).isPresent()) {
            throw new BadRequestException("Coupon code already exists");
        }
        coupon.setCode(coupon.getCode().trim().toUpperCase());
        Coupon saved = couponRepository.save(coupon);
        auditService.record(adminEmail, "CREATE_COUPON", "COUPON", saved.getCode(),
                saved.getDiscountType() + " " + saved.getDiscountValue());
        return saved;
    }

    public List<Coupon> getAllCoupons() {
        return couponRepository.findAll();
    }

    public Map<String, Object> getSalesReport() {
        var orders = orderRepository.findAllByOrderByCreatedAtDesc();
        BigDecimal totalRevenue = orderRepository.calculateTotalRevenue();
        long paidOrders = orders.stream().filter(o -> "PAID".equals(o.getPaymentStatus())).count();
        long cancelledOrders = orders.stream().filter(o -> "CANCELLED".equals(o.getStatus())).count();
        return Map.of(
                "totalOrders", orders.size(),
                "paidOrders", paidOrders,
                "cancelledOrders", cancelledOrders,
                "totalRevenue", totalRevenue
        );
    }

    public User toggleUserStatus(Long userId, String adminEmail) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        u.setActive(!u.isActive());
        User saved = userRepository.save(u);
        auditService.record(adminEmail, "TOGGLE_USER_STATUS", "USER", userId.toString(), "Active=" + saved.isActive());
        return saved;
    }
}
