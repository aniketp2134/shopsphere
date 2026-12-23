package com.shopsphere.controller;

import com.shopsphere.dto.OrderDtos.ReviewRequest;
import com.shopsphere.dto.OrderDtos.ReviewResponse;
import com.shopsphere.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ReviewResponse>> getReviews(@PathVariable Long productId) {
        return ResponseEntity.ok(reviewService.getProductReviews(productId));
    }

    @PostMapping("/product/{productId}")
    public ResponseEntity<ReviewResponse> addOrUpdateReview(Authentication auth,
                                                            @PathVariable Long productId,
                                                            @Valid @RequestBody ReviewRequest req) {
        return ResponseEntity.ok(reviewService.upsertReview(auth.getName(), productId, req));
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Map<String, String>> deleteReview(Authentication auth, @PathVariable Long reviewId) {
        reviewService.deleteReview(auth.getName(), reviewId);
        return ResponseEntity.ok(Map.of("message", "Review deleted"));
    }
}
