package com.shopsphere.service;

import com.shopsphere.dto.OrderDtos.*;
import com.shopsphere.entity.Cart;
import com.shopsphere.entity.CartItem;
import com.shopsphere.entity.Product;
import com.shopsphere.entity.User;
import com.shopsphere.exception.InsufficientStockException;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.repository.CartRepository;
import com.shopsphere.repository.ProductRepository;
import com.shopsphere.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(CartRepository cartRepository, ProductRepository productRepository, UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CartResponse getCart(String email) {
        Cart cart = getOrCreateCart(email);
        return mapCart(cart);
    }

    @Transactional
    public CartResponse addItem(String email, CartItemRequest req) {
        Cart cart = getOrCreateCart(email);
        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        int availableStock = product.getInventory() != null ? product.getInventory().getStockQuantity() : 0;
        Optional<CartItem> existing = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(product.getId()))
                .findFirst();

        int newQty = existing.map(i -> i.getQuantity() + req.getQuantity()).orElse(req.getQuantity());
        if (newQty > availableStock) {
            throw new InsufficientStockException("Only " + availableStock + " units available for " + product.getName());
        }

        if (existing.isPresent()) {
            existing.get().setQuantity(newQty);
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(req.getQuantity());
            cart.getItems().add(item);
        }

        return mapCart(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse updateQuantity(String email, Long itemId, int quantity) {
        Cart cart = getOrCreateCart(email);
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        int availableStock = item.getProduct().getInventory() != null ? item.getProduct().getInventory().getStockQuantity() : 0;
        if (quantity > availableStock) {
            throw new InsufficientStockException("Only " + availableStock + " units in stock");
        }
        item.setQuantity(quantity);
        return mapCart(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse removeItem(String email, Long itemId) {
        Cart cart = getOrCreateCart(email);
        cart.getItems().removeIf(i -> i.getId().equals(itemId));
        return mapCart(cartRepository.save(cart));
    }

    @Transactional
    public void clearCart(Cart cart) {
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    public Cart getOrCreateCart(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            Cart c = new Cart();
            c.setUser(user);
            return cartRepository.save(c);
        });
    }

    private CartResponse mapCart(Cart cart) {
        CartResponse resp = new CartResponse();
        resp.setCartId(cart.getId());
        List<CartItemView> views = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int count = 0;

        for (CartItem item : cart.getItems()) {
            Product p = item.getProduct();
            CartItemView v = new CartItemView();
            v.setItemId(item.getId());
            v.setProductId(p.getId());
            v.setProductName(p.getName());
            v.setBrand(p.getBrand());
            v.setImageUrl(p.getImages().isEmpty() ? "" : p.getImages().get(0).getImageUrl());
            v.setUnitPrice(p.getEffectivePrice());
            v.setQuantity(item.getQuantity());
            v.setAvailableStock(p.getInventory() != null ? p.getInventory().getStockQuantity() : 0);
            BigDecimal lineTotal = p.getEffectivePrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            v.setLineTotal(lineTotal);
            views.add(v);
            subtotal = subtotal.add(lineTotal);
            count += item.getQuantity();
        }
        resp.setItems(views);
        resp.setTotalItems(count);
        resp.setSubtotal(subtotal);
        return resp;
    }
}
