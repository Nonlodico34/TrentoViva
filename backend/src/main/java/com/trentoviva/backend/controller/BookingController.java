package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.BookingDtos.*;
import com.trentoviva.backend.model.UserRole;
import com.trentoviva.backend.service.BookingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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

    @GetMapping("/me")
    public ResponseEntity<List<BookingResponse>> myBookings(
            Authentication auth,
            @RequestParam(required = false) UserRole asRole
    ) {
        Long userId = (Long) auth.getPrincipal();
        Set<UserRole> roles = extractRoles(auth);
        return ResponseEntity.ok(bookingService.listMyBookings(userId, roles, asRole));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBooking(
            @PathVariable Long id,
            Authentication auth
    ) {
        Long userId = (Long) auth.getPrincipal();
        Set<UserRole> roles = extractRoles(auth);
        return ResponseEntity.ok(bookingService.getBookingDetails(id, userId, roles));
    }

    @GetMapping("/{id}/contract/preview")
    public ResponseEntity<ContractPreviewResponse> previewContract(
            @PathVariable Long id,
            Authentication auth
    ) {
        Long userId = (Long) auth.getPrincipal();
        Set<UserRole> roles = extractRoles(auth);
        return ResponseEntity.ok(bookingService.getContractPreview(id, userId, roles));
    }

    @PostMapping("/{id}/contract/otp")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<ContractOtpResponse> requestContractOtp(
            @PathVariable Long id,
            Authentication auth
    ) {
        Long creatorId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(bookingService.requestContractOtp(id, creatorId));
    }

    @PostMapping("/{id}/contract/accept")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<BookingResponse> acceptContract(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody ContractAcceptRequest request,
            HttpServletRequest httpRequest
    ) {
        Long creatorId = (Long) auth.getPrincipal();
        String ip = httpRequest.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = httpRequest.getRemoteAddr();
        }
        return ResponseEntity.ok(bookingService.acceptContract(id, creatorId, request, ip));
    }

    @GetMapping(value = "/{id}/documents", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadDocuments(
            @PathVariable Long id,
            Authentication auth
    ) {
        Long userId = (Long) auth.getPrincipal();
        Set<UserRole> roles = extractRoles(auth);
        byte[] pdf = bookingService.generateBookingDocumentPdf(id, userId, roles);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"booking-" + id + "-documents.pdf\"")
                .body(pdf);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id,
            Authentication auth,
            @RequestBody(required = false) CancelBookingRequest request
    ) {
        Long userId = (Long) auth.getPrincipal();
        Set<UserRole> roles = extractRoles(auth);
        String reason = request != null ? request.reason() : null;
        return ResponseEntity.ok(bookingService.cancelBooking(id, userId, roles, reason));
    }

    private Set<UserRole> extractRoles(Authentication auth) {
        Set<UserRole> roles = new LinkedHashSet<>();
        for (GrantedAuthority ga : auth.getAuthorities()) {
            String authority = ga.getAuthority();
            if (authority.startsWith("ROLE_")) {
                roles.add(UserRole.valueOf(authority.substring(5)));
            }
        }
        if (roles.isEmpty()) {
            roles.add(UserRole.CITIZEN);
        }
        return roles;
    }
}