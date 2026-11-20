package com.trentoviva.backend.dto;

import com.trentoviva.backend.model.MediaType;
import com.trentoviva.backend.model.SpaceCategory;
import com.trentoviva.backend.model.SpaceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public final class SpaceDtos {
    private SpaceDtos() {}

    public record SpaceRequest(
            @NotBlank String title,
            @NotBlank String description,
            @NotBlank String address,
            String neighborhood,
            @NotNull Double latitude,
            @NotNull Double longitude,
            @NotNull @Positive Double areaSqm,
            @NotNull @Positive Double dailyPrice,
            @NotNull SpaceCategory category,
            Boolean suspended
    ) {}

    public record SpaceMediaResponse(
            Long id,
            MediaType mediaType,
            String fileUrl
    ) {}

    public record BookedDateRange(
            String startDate,
            String endDate
    ) {}

    public record SpaceResponse(
            Long id,
            Long landlordId,
            String title,
            String description,
            String address,
            String neighborhood,
            double latitude,
            double longitude,
            double areaSqm,
            double dailyPrice,
            SpaceCategory category,
            SpaceStatus status,
            String rejectionReason,
            List<SpaceMediaResponse> media,
            List<BookedDateRange> bookedRanges,
            double averageRating
    ) {}

    public record ValidationRequest(
            @NotNull Boolean approved,
            String rejectionReason
    ) {}
}
