package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.BookingDtos.*;
import com.trentoviva.backend.model.UserRole;
import com.trentoviva.backend.service.BookingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/quote")
    public ResponseEntity<QuoteResponse> quote(@Valid @RequestBody QuoteRequest request) {
        return ResponseEntity.ok(bookingService.calculateQuote(request));
    }

    @PostMapping
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<BookingResponse> createBooking(
            Authentication auth,
            @Valid @RequestBody QuoteRequest request
    ) {
        Long creatorId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(creatorId, request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<BookingResponse>> myBookings(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        UserRole role = extractRole(auth);
        return ResponseEntity.ok(bookingService.listMyBookings(userId, role));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBooking(
            @PathVariable Long id,
            Authentication auth
    ) {
        Long userId = (Long) auth.getPrincipal();
        UserRole role = extractRole(auth);
        return ResponseEntity.ok(bookingService.getBookingDetails(id, userId, role));
    }

    @PostMapping("/{id}/accept-contract")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<BookingResponse> acceptContract(
            @PathVariable Long id,
            Authentication auth,
            HttpServletRequest httpRequest
    ) {
        Long creatorId = (Long) auth.getPrincipal();
        String ip = httpRequest.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = httpRequest.getRemoteAddr();
        }
        return ResponseEntity.ok(bookingService.acceptContract(id, creatorId, ip));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id,
            Authentication auth,
            @RequestBody(required = false) CancelBookingRequest request
    ) {
        Long userId = (Long) auth.getPrincipal();
        UserRole role = extractRole(auth);
        String reason = request != null ? request.reason() : null;
        return ResponseEntity.ok(bookingService.cancelBooking(id, userId, role, reason));
    }

    private UserRole extractRole(Authentication auth) {
        for (GrantedAuthority ga : auth.getAuthorities()) {
            String authority = ga.getAuthority();
            if (authority.startsWith("ROLE_")) {
                return UserRole.valueOf(authority.substring(5));
            }
        }
        return UserRole.CITIZEN;
    }
}
