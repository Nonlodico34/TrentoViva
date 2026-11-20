package com.trentoviva.backend.dto;

import com.trentoviva.backend.model.EventCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class EventDtos {
    private EventDtos() {}

    public record EventRequest(
            @NotNull Long bookingId,
            @NotBlank String title,
            @NotBlank String description,
            @NotNull EventCategory category,
            @NotBlank String openingHours,
            String coverImageUrl
    ) {}

    public record EventResponse(
            Long id,
            Long bookingId,
            Long spaceId,
            String title,
            String description,
            EventCategory category,
            String openingHours,
            String coverImageUrl,
            String address,
            double latitude,
            double longitude,
            String startDate,
            String endDate,
            boolean isActive
    ) {}
}
