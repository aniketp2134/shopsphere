package com.shopsphere.service;

import com.shopsphere.dto.OrderDtos.*;
import com.shopsphere.entity.*;
import com.shopsphere.exception.BadRequestException;
import com.shopsphere.exception.InsufficientStockException;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private static final BigDecimal FREE_DELIVERY_THRESHOLD = new BigDecimal("999.00");
    private static final BigDecimal STANDARD_DELIVERY_CHARGE = new BigDecimal("79.00");

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final InventoryRepository inventoryRepository;
    private final CouponRepository couponRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public OrderService(OrderRepository orderRepository,
                        CartService cartService,
                        InventoryRepository inventoryRepository,
                        CouponRepository couponRepository,
                        AddressRepository addressRepository,
                        UserRepository userRepository,
                        ReturnRequestRepository returnRequestRepository,
                        NotificationService notificationService,
                        AuditService auditService) {
        this.orderRepository = orderRepository;
        this.cartService = cartService;
        this.inventoryRepository = inventoryRepository;
        this.couponRepository = couponRepository;
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
        this.returnRequestRepository = returnRequestRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public OrderResponse createOrder(String email, CreateOrderRequest req) {
        // Idempotency protection against duplicate order clicks
        if (req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()) {
            Optional<Order> existing = orderRepository.findByIdempotencyKey(req.getIdempotencyKey());
            if (existing.isPresent()) {
                return toResponse(existing.get());
            }
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Cart cart = cartService.getOrCreateCart(email);

        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Your shopping cart is empty.");
        }

        String resolvedAddress = resolveShippingAddress(user, req);

        Order order = new Order();
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setIdempotencyKey(req.getIdempotencyKey());
        order.setUser(user);
        order.setShippingAddress(resolvedAddress);

        BigDecimal subtotal = BigDecimal.ZERO;

        // Atomic stock deduction prevents overselling under concurrent checkout requests
        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            if (!product.isActive()) {
                throw new BadRequestException("Product is no longer available: " + product.getName());
            }

            int updatedRows = inventoryRepository.decrementStockAtomically(product.getId(), cartItem.getQuantity());
            if (updatedRows == 0) {
                throw new InsufficientStockException("Insufficient stock for product: " + product.getName());
            }

            BigDecimal unitPrice = product.getEffectivePrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            subtotal = subtotal.add(lineTotal);

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(product);
            oi.setProductName(product.getName());
            oi.setUnitPrice(unitPrice);
            oi.setQuantity(cartItem.getQuantity());
            oi.setLineTotal(lineTotal);
            order.getItems().add(oi);
        }

        BigDecimal discount = BigDecimal.ZERO;
        if (req.getCouponCode() != null && !req.getCouponCode().isBlank()) {
            Coupon coupon = validateCoupon(req.getCouponCode().trim(), subtotal);
            discount = calculateDiscount(coupon, subtotal);
            coupon.setUsedCount(coupon.getUsedCount() + 1);
            couponRepository.save(coupon);
            order.setCouponCode(coupon.getCode());
        }

        BigDecimal discountedSubtotal = subtotal.subtract(discount).max(BigDecimal.ZERO);
        BigDecimal delivery = discountedSubtotal.compareTo(FREE_DELIVERY_THRESHOLD) >= 0
                ? BigDecimal.ZERO : STANDARD_DELIVERY_CHARGE;
        BigDecimal total = discountedSubtotal.add(delivery);

        order.setSubtotal(subtotal);
        order.setDiscountAmount(discount);
        order.setDeliveryCharge(delivery);
        order.setTotalAmount(total);
        order.setStatus("PENDING");
        order.setPaymentStatus("PENDING");

        Order saved = orderRepository.save(order);
        cartService.clearCart(cart);

        notificationService.notifyUser(user, "Order Created: " + saved.getOrderNumber(),
                "Your order of Rs. " + saved.getTotalAmount() + " has been placed. Complete payment to confirm shipment.");

        return toResponse(saved);
    }

    public Coupon validateCoupon(String code, BigDecimal subtotal) {
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new BadRequestException("Invalid coupon code: " + code));
        if (!coupon.isActive()) {
            throw new BadRequestException("Coupon is inactive");
        }
        if (coupon.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Coupon has expired");
        }
        if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new BadRequestException("Coupon usage limit reached");
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new BadRequestException("Minimum order amount for this coupon is Rs. " + coupon.getMinOrderAmount());
        }
        return coupon;
    }

    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal discount;
        if ("PERCENTAGE".equalsIgnoreCase(coupon.getDiscountType())) {
            discount = subtotal.multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscount() != null && discount.compareTo(coupon.getMaxDiscount()) > 0) {
                discount = coupon.getMaxDiscount();
            }
        } else {
            discount = coupon.getDiscountValue();
        }
        return discount.min(subtotal);
    }

    public List<OrderResponse> getMyOrders(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::toResponse).toList();
    }

    public OrderResponse getOrderById(String email, Long orderId, boolean isAdmin) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!isAdmin && !order.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new BadRequestException("Access denied to this order");
        }
        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(String email, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new BadRequestException("You can only cancel your own orders");
        }
        if (!List.of("PENDING", "CONFIRMED").contains(order.getStatus())) {
            throw new BadRequestException("Order cannot be cancelled once it is " + order.getStatus());
        }

        order.setStatus("CANCELLED");
        if ("PAID".equals(order.getPaymentStatus())) {
            order.setPaymentStatus("REFUNDED");
        }
        for (OrderItem item : order.getItems()) {
            inventoryRepository.incrementStockAtomically(item.getProduct().getId(), item.getQuantity());
        }
        Order saved = orderRepository.save(order);
        notificationService.notifyUser(order.getUser(), "Order Cancelled: " + saved.getOrderNumber(),
                "Your order has been cancelled and inventory has been restocked.");
        return toResponse(saved);
    }

    @Transactional
    public OrderResponse requestReturn(String email, Long orderId, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new BadRequestException("You can only request return for your own orders");
        }
        if (!"DELIVERED".equals(order.getStatus())) {
            throw new BadRequestException("Return can only be requested for delivered orders");
        }
        ReturnRequest ret = new ReturnRequest();
        ret.setOrder(order);
        ret.setUser(order.getUser());
        ret.setReason(reason);
        returnRequestRepository.save(ret);

        order.setStatus("RETURN_REQUESTED");
        Order saved = orderRepository.save(order);
        notificationService.notifyUser(order.getUser(), "Return Requested: " + order.getOrderNumber(),
                "Your return request is under review.");
        return toResponse(saved);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, String newStatus, String adminEmail) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        order.setStatus(newStatus.toUpperCase());
        Order saved = orderRepository.save(order);
        auditService.record(adminEmail, "UPDATE_ORDER_STATUS", "ORDER", saved.getOrderNumber(), "Status -> " + newStatus);
        notificationService.notifyUser(order.getUser(), "Order Status Updated: " + saved.getOrderNumber(),
                "Your order is now " + saved.getStatus() + ".");
        return toResponse(saved);
    }

    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    private String resolveShippingAddress(User user, CreateOrderRequest req) {
        if (req.getAddressId() != null) {
            Address addr = addressRepository.findById(req.getAddressId())
                    .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
            if (!addr.getUser().getId().equals(user.getId())) {
                throw new BadRequestException("Invalid delivery address");
            }
            return addr.formatFull();
        }
        if (req.getShippingAddress() != null && !req.getShippingAddress().isBlank()) {
            return req.getShippingAddress().trim();
        }
        throw new BadRequestException("Shipping address is required");
    }

    public OrderResponse toResponse(Order o) {
        OrderResponse dto = new OrderResponse();
        dto.setId(o.getId());
        dto.setOrderNumber(o.getOrderNumber());
        dto.setCustomerName(o.getUser().getFullName());
        dto.setCustomerEmail(o.getUser().getEmail());
        dto.setShippingAddress(o.getShippingAddress());
        dto.setSubtotal(o.getSubtotal());
        dto.setDiscountAmount(o.getDiscountAmount());
        dto.setDeliveryCharge(o.getDeliveryCharge());
        dto.setTotalAmount(o.getTotalAmount());
        dto.setCouponCode(o.getCouponCode());
        dto.setStatus(o.getStatus());
        dto.setPaymentStatus(o.getPaymentStatus());
        dto.setCreatedAt(o.getCreatedAt());
        dto.setItems(o.getItems().stream().map(item -> {
            OrderItemView v = new OrderItemView();
            v.setProductId(item.getProduct().getId());
            v.setProductName(item.getProductName());
            v.setUnitPrice(item.getUnitPrice());
            v.setQuantity(item.getQuantity());
            v.setLineTotal(item.getLineTotal());
            return v;
        }).toList());
        return dto;
    }
}
