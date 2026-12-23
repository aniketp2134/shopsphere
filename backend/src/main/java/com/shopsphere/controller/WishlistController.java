package com.shopsphere.controller;

import com.shopsphere.dto.ProductDtos.ProductResponse;
import com.shopsphere.service.WishlistService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getWishlist(Authentication auth) {
        return ResponseEntity.ok(wishlistService.getWishlist(auth.getName()));
    }

    @PostMapping("/{productId}")
    public ResponseEntity<List<ProductResponse>> add(Authentication auth, @PathVariable Long productId) {
        return ResponseEntity.ok(wishlistService.addProduct(auth.getName(), productId));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<List<ProductResponse>> remove(Authentication auth, @PathVariable Long productId) {
        return ResponseEntity.ok(wishlistService.removeProduct(auth.getName(), productId));
    }
}
