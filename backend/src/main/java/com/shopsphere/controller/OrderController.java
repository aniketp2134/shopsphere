package com.shopsphere.controller;

import com.shopsphere.dto.OrderDtos.*;
import com.shopsphere.entity.Coupon;
import com.shopsphere.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(Authentication auth, @RequestBody CreateOrderRequest req) {
        return ResponseEntity.ok(orderService.createOrder(auth.getName(), req));
    }

    @GetMapping("/my")
    public ResponseEntity<List<OrderResponse>> myOrders(Authentication auth) {
        return ResponseEntity.ok(orderService.getMyOrders(auth.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(Authentication auth, @PathVariable Long id) {
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(orderService.getOrderById(auth.getName(), id, isAdmin));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(Authentication auth, @PathVariable Long id) {
        return ResponseEntity.ok(orderService.cancelOrder(auth.getName(), id));
    }

    @PostMapping("/{id}/return")
    public ResponseEntity<OrderResponse> requestReturn(Authentication auth, @PathVariable Long id,
                                                       @Valid @RequestBody ReturnOrderRequest req) {
        return ResponseEntity.ok(orderService.requestReturn(auth.getName(), id, req.getReason()));
    }

    @PostMapping("/validate-coupon")
    public ResponseEntity<Map<String, Object>> validateCoupon(@RequestBody Map<String, Object> body) {
        String code = String.valueOf(body.get("code"));
        BigDecimal subtotal = new BigDecimal(String.valueOf(body.get("subtotal")));
        Coupon coupon = orderService.validateCoupon(code, subtotal);
        BigDecimal discount = orderService.calculateDiscount(coupon, subtotal);
        return ResponseEntity.ok(Map.of(
                "valid", true,
                "code", coupon.getCode(),
                "discountAmount", discount
        ));
    }
}
