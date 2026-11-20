package com.trentoviva.backend.dto;

import com.trentoviva.backend.model.UserRole;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public final class ReviewDtos {
    private ReviewDtos() {}

    public record ReviewRequest(
            @NotNull Long bookingId,
            @NotNull @Min(1) @Max(5) Integer rating,
            String comment,
            Boolean isPublic
    ) {}

    public record ReviewResponse(
            Long id,
            Long bookingId,
            Long authorId,
            String authorName,
            Long targetUserId,
            Long spaceId,
            UserRole authorRole,
            int rating,
            String comment,
            boolean isPublic,
            String createdAt
    ) {}
}
