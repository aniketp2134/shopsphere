package com.shopsphere.service;

import com.shopsphere.dto.ProductDtos.ProductResponse;
import com.shopsphere.entity.Product;
import com.shopsphere.entity.User;
import com.shopsphere.entity.Wishlist;
import com.shopsphere.entity.WishlistItem;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.repository.ProductRepository;
import com.shopsphere.repository.UserRepository;
import com.shopsphere.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    public WishlistService(WishlistRepository wishlistRepository, UserRepository userRepository,
                           ProductRepository productRepository, ProductService productService) {
        this.wishlistRepository = wishlistRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.productService = productService;
    }

    @Transactional
    public List<ProductResponse> getWishlist(String email) {
        Wishlist wishlist = getOrCreateWishlist(email);
        return wishlist.getItems().stream()
                .map(i -> productService.toResponse(i.getProduct()))
                .toList();
    }

    @Transactional
    public List<ProductResponse> addProduct(String email, Long productId) {
        Wishlist wishlist = getOrCreateWishlist(email);
        boolean exists = wishlist.getItems().stream().anyMatch(i -> i.getProduct().getId().equals(productId));
        if (!exists) {
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
            WishlistItem item = new WishlistItem();
            item.setWishlist(wishlist);
            item.setProduct(product);
            wishlist.getItems().add(item);
            wishlistRepository.save(wishlist);
        }
        return getWishlist(email);
    }

    @Transactional
    public List<ProductResponse> removeProduct(String email, Long productId) {
        Wishlist wishlist = getOrCreateWishlist(email);
        wishlist.getItems().removeIf(i -> i.getProduct().getId().equals(productId));
        wishlistRepository.save(wishlist);
        return getWishlist(email);
    }

    private Wishlist getOrCreateWishlist(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return wishlistRepository.findByUserId(user.getId()).orElseGet(() -> {
            Wishlist w = new Wishlist();
            w.setUser(user);
            return wishlistRepository.save(w);
        });
    }
}
