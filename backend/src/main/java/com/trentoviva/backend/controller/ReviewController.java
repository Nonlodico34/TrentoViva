package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.ReviewDtos.ReviewRequest;
import com.trentoviva.backend.dto.ReviewDtos.ReviewResponse;
import com.trentoviva.backend.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/bookings/{id}/reviews")
    public ResponseEntity<ReviewResponse> createReview(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody ReviewRequest request
    ) {
        Long authorId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.createReview(id, authorId, request));
    }

    @GetMapping("/spaces/{id}/reviews")
    public ResponseEntity<List<ReviewResponse>> getSpaceReviews(
            @PathVariable Long id,
            Authentication auth
    ) {
        Long requesterId = (auth != null && auth.getPrincipal() instanceof Long uid) ? uid : null;
        return ResponseEntity.ok(reviewService.getSpaceReviews(id, requesterId));
    }

    @GetMapping("/users/{id}/reviews/given")
    public ResponseEntity<List<ReviewResponse>> getGivenReviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.getGivenReviews(id));
    }

    @GetMapping("/users/{id}/reviews/received")
    public ResponseEntity<List<ReviewResponse>> getReceivedReviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.getReceivedReviews(id));
    }
}
