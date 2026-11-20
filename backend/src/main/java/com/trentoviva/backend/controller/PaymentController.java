package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.BookingDtos.CreatePaymentIntentRequest;
import com.trentoviva.backend.dto.BookingDtos.PaymentIntentResponse;
import com.trentoviva.backend.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments/stripe")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-intent")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<PaymentIntentResponse> createIntent(
            Authentication auth,
            @Valid @RequestBody CreatePaymentIntentRequest request
    ) {
        Long creatorId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(paymentService.createPaymentIntent(creatorId, request));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestHeader(value = "Stripe-Signature", required = false) String sigHeader,
            @RequestBody String payload
    ) {
        paymentService.handleWebhook(payload, sigHeader);
        return ResponseEntity.ok().build();
    }
}
