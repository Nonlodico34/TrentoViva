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
            Long spaceId,
            String startDate,
            String endDate,
            int totalDays,
            double dailyPrice,
            double baseRentAmount,
            double creatorFeeAmount,
            double totalCreatorPaid,
            double landlordFeeAmount,
            double netLandlordPayout
    ) {}

    public record ContractResponse(
            Long id,
            Long bookingId,
            String contractText,
            boolean acceptedByCreator,
            String acceptedAt
    ) {}

    public record BookingResponse(
            Long id,
            Long spaceId,
            String spaceTitle,
            String spaceAddress,
            Long creatorId,
            Long landlordId,
            String startDate,
            String endDate,
            int totalDays,
            double baseRentAmount,
            double creatorFeeAmount,
            double landlordFeeAmount,
            double totalCreatorPaid,
            double netLandlordPayout,
            BookingStatus status,
            String stripePaymentIntentId,
            String cancellationReason,
            ContractResponse contract
    ) {}

    public record CancelBookingRequest(
            String reason
    ) {}

    public record CreatePaymentIntentRequest(
            @NotNull Long bookingId
    ) {}

    public record PaymentIntentResponse(
            Long bookingId,
            String paymentIntentId,
            String clientSecret,
            long amountCents,
            String currency
    ) {}
}
