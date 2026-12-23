package com.shopsphere.controller;

import com.shopsphere.dto.OrderDtos.OrderResponse;
import com.shopsphere.dto.OrderDtos.StatusUpdateRequest;
import com.shopsphere.dto.ProductDtos.CategoryDto;
import com.shopsphere.dto.ProductDtos.ProductRequest;
import com.shopsphere.dto.ProductDtos.ProductResponse;
import com.shopsphere.entity.AuditLog;
import com.shopsphere.entity.Coupon;
import com.shopsphere.service.AdminService;
import com.shopsphere.service.AuditService;
import com.shopsphere.service.OrderService;
import com.shopsphere.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final ProductService productService;
    private final OrderService orderService;
    private final AuditService auditService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public AdminController(AdminService adminService, ProductService productService,
                           OrderService orderService, AuditService auditService) {
        this.adminService = adminService;
        this.productService = productService;
        this.orderService = orderService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> dashboard() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    @GetMapping("/users")
    public ResponseEntity<List<Map<String, Object>>> users() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @PatchMapping("/users/{id}/toggle")
    public ResponseEntity<Map<String, Object>> toggleUser(@PathVariable Long id, Authentication auth) {
        var u = adminService.toggleUserStatus(id, auth.getName());
        return ResponseEntity.ok(Map.of("id", u.getId(), "active", u.isActive()));
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryDto> createCategory(@Valid @RequestBody CategoryDto dto, Authentication auth) {
        return ResponseEntity.ok(productService.createCategory(dto, auth.getName()));
    }

    @PostMapping("/products")
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest req, Authentication auth) {
        return ResponseEntity.ok(productService.createProduct(req, auth.getName()));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ProductResponse> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req,
                                                         Authentication auth) {
        return ResponseEntity.ok(productService.updateProduct(id, req, auth.getName()));
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Map<String, String>> deleteProduct(@PathVariable Long id, Authentication auth) {
        productService.deleteProduct(id, auth.getName());
        return ResponseEntity.ok(Map.of("message", "Product deactivated"));
    }

    @PostMapping("/products/upload-image")
    public ResponseEntity<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) throws IOException {
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path target = dir.resolve(filename);
        file.transferTo(target);
        return ResponseEntity.ok(Map.of("imageUrl", "/uploads/" + filename));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> allOrders() {
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    @PatchMapping("/orders/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(@PathVariable Long id,
                                                           @Valid @RequestBody StatusUpdateRequest req,
                                                           Authentication auth) {
        return ResponseEntity.ok(orderService.updateOrderStatus(id, req.getStatus(), auth.getName()));
    }

    @GetMapping("/inventory")
    public ResponseEntity<List<Map<String, Object>>> inventory() {
        return ResponseEntity.ok(adminService.getInventoryOverview());
    }

    @PatchMapping("/inventory/{productId}")
    public ResponseEntity<Map<String, Object>> updateStock(@PathVariable Long productId,
                                                           @RequestBody Map<String, Integer> body,
                                                           Authentication auth) {
        return ResponseEntity.ok(adminService.updateStock(productId, body.get("stockQuantity"), auth.getName()));
    }

    @GetMapping("/reports/sales")
    public ResponseEntity<Map<String, Object>> salesReport() {
        return ResponseEntity.ok(adminService.getSalesReport());
    }

    @GetMapping("/coupons")
    public ResponseEntity<List<Coupon>> getCoupons() {
        return ResponseEntity.ok(adminService.getAllCoupons());
    }

    @PostMapping("/coupons")
    public ResponseEntity<Coupon> createCoupon(@RequestBody Coupon coupon, Authentication auth) {
        return ResponseEntity.ok(adminService.createCoupon(coupon, auth.getName()));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLog>> auditLogs() {
        return ResponseEntity.ok(auditService.getRecentLogs());
    }
}
