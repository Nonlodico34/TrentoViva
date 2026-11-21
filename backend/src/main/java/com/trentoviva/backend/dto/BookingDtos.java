package com.trentoviva.backend.dto;

import com.trentoviva.backend.model.BookingStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class BookingDtos {
    private BookingDtos() {}

    public record QuoteRequest(
            @NotNull Long spaceId,
            @NotBlank String startDate,
            @NotBlank String endDate
    ) {}

    public record QuoteResponse(
            boolean available,
            int totalDays,
            double baseAmount,
            double creatorFee,
            double landlordFee,
            double totalChargedAmount,
            double landlordNetPayout
    ) {}

    public record ContractPreviewResponse(
            Long bookingId,
            String contractText,
            boolean isAccepted
    ) {}

    public record ContractOtpResponse(
            Long bookingId,
            String message,
            String devOtpCode
    ) {}

    public record ContractAcceptRequest(
            @NotNull Boolean accepted,
            String otpCode
    ) {}

    public record BookingResponse(
            Long id,
            Long spaceId,
            Long creatorId,
            String startDate,
            String endDate,
            int totalDays,
            double totalChargedAmount,
            double landlordNetPayout,
            BookingStatus status,
            boolean canReview
    ) {}

    public record CancelBookingRequest(
            String reason
    ) {}

    public record CreatePaymentIntentRequest(
            @NotNull Long bookingId
    ) {}

    public record PaymentIntentResponse(
            String clientSecret,
            String paymentIntentId
    ) {}
}
