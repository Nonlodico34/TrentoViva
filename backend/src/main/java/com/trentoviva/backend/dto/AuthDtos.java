package com.trentoviva.backend.dto;

import com.trentoviva.backend.model.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password,
            @NotNull UserRole role,
            @NotBlank String fullName,
            String phone,
            String taxCodeOrVat
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UpdateUserRequest(
            String fullName,
            String phone,
            String bio,
            String avatarUrl,
            String taxCodeOrVat
    ) {}

    public record EnableRoleRequest(
            @NotNull UserRole role,
            String taxCodeOrVat
    ) {}

    public record UserProfileResponse(
            Long id,
            String email,
            UserRole role,
            List<UserRole> roles,
            String fullName,
            String phone,
            String bio,
            String avatarUrl,
            String taxCodeOrVat
    ) {}

    public record PublicUserProfileResponse(
            Long id,
            String fullName,
            String avatarUrl,
            String bio,
            double averageRating,
            int reviewsCount
    ) {}

    public record AuthResponse(
            String token,
            UserProfileResponse user
    ) {}

    public record GoogleOAuthRequest(
            @NotBlank String idToken,
            UserRole role
    ) {}
}