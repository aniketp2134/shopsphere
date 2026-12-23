package com.shopsphere.controller;

import com.shopsphere.dto.OrderDtos.CartItemRequest;
import com.shopsphere.dto.OrderDtos.CartResponse;
import com.shopsphere.dto.OrderDtos.UpdateQuantityRequest;
import com.shopsphere.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartResponse> getCart(Authentication auth) {
        return ResponseEntity.ok(cartService.getCart(auth.getName()));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(Authentication auth, @Valid @RequestBody CartItemRequest req) {
        return ResponseEntity.ok(cartService.addItem(auth.getName(), req));
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<CartResponse> updateItem(Authentication auth, @PathVariable Long id,
                                                   @Valid @RequestBody UpdateQuantityRequest req) {
        return ResponseEntity.ok(cartService.updateQuantity(auth.getName(), id, req.getQuantity()));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<CartResponse> removeItem(Authentication auth, @PathVariable Long id) {
        return ResponseEntity.ok(cartService.removeItem(auth.getName(), id));
    }
}
