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

    @PostMapping("/reviews")
    public ResponseEntity<ReviewResponse> createReview(
            Authentication auth,
            @Valid @RequestBody ReviewRequest request
    ) {
        Long authorId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.createReview(authorId, request));
    }

    @GetMapping("/users/{id}/reviews")
    public ResponseEntity<List<ReviewResponse>> getUserReviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.getUserReviews(id));
    }

    @GetMapping("/spaces/{id}/reviews")
    public ResponseEntity<List<ReviewResponse>> getSpaceReviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.getSpaceReviews(id));
    }
}
