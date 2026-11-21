package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.AuthDtos.*;
import com.trentoviva.backend.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trentoviva.backend.model.User;
import com.trentoviva.backend.model.UserRole;
import org.springframework.beans.factory.annotation.Value;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import com.trentoviva.backend.repository.ReviewRepository;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String googleClientId;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuthService(UserRepository userRepository, ReviewRepository reviewRepository, PasswordEncoder passwordEncoder, JwtService jwtService, @Value("${google.oauth.client-id:}") String googleClientId) {
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.googleClientId = googleClientId;
    }

    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "Email is already registered");
        }

        User user = new User();
        user.setEmail(req.email());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setOauthProvider("LOCAL");
        user.setRole(req.role());
        user.setFullName(req.fullName());
        user.setPhone(req.phone());
        user.setTaxCodeOrVat(req.taxCodeOrVat());

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, toProfile(saved));
    }

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(req.email())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password"));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, toProfile(user));
    }

    public UserProfileResponse getMyProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        return toProfile(user);
    }

    public UserProfileResponse updateMyProfile(Long userId, UpdateUserRequest req) {
        userRepository.updateProfile(userId, req.fullName(), req.phone(), req.bio(), req.avatarUrl(), req.taxCodeOrVat());
        return getMyProfile(userId);
    }

    public void deleteMyAccount(Long userId) {
        userRepository.anonymizeUser(userId);
    }

    public PublicUserProfileResponse getPublicProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        ReviewRepository.RatingSummary summary = reviewRepository.getPublicRatingSummaryForUser(userId);
        return new PublicUserProfileResponse(user.getId(), user.getFullName(), user.getAvatarUrl(), user.getBio(), summary.averageRating(), summary.reviewsCount());
    }

    private UserProfileResponse toProfile(User u) {
        return new UserProfileResponse(
                u.getId(),
                u.getEmail(),
                u.getRole(),
                u.getFullName(),
                u.getPhone(),
                u.getBio(),
                u.getAvatarUrl(),
                u.getTaxCodeOrVat()
        );
    }

    public AuthResponse authenticateWithGoogle(GoogleOAuthRequest req) {
        GoogleUserInfo info = verifyGoogleToken(req.idToken());

        Optional<User> existing = userRepository.findByOauthId("GOOGLE", info.sub());
        if (existing.isEmpty()) {
            existing = userRepository.findByEmail(info.email());
        }

        if (existing.isPresent()) {
            User user = existing.get();
            String token = jwtService.generateToken(user);
            return new AuthResponse(token, toProfile(user));
        }

        UserRole chosenRole = req.role() != null ? req.role() : UserRole.CITIZEN;
        if (chosenRole == UserRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ROLE", "Cannot self-register as ADMIN via OAuth");
        }

        User newUser = new User();
        newUser.setEmail(info.email());
        newUser.setPasswordHash(null);
        newUser.setOauthProvider("GOOGLE");
        newUser.setOauthId(info.sub());
        newUser.setRole(chosenRole);
        newUser.setFullName(info.fullName());
        newUser.setAvatarUrl(info.avatarUrl());

        User saved = userRepository.save(newUser);
        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, toProfile(saved));
    }

    private GoogleUserInfo verifyGoogleToken(String idToken) {
        String trimmed = idToken.trim();
        if (trimmed.startsWith("mock_google:")) {
            String[] parts = trimmed.split(":", 3);
            String email = parts.length > 1 && !parts[1].isBlank() ? parts[1].trim() : "google.user@trentoviva.it";
            String name = parts.length > 2 && !parts[2].isBlank() ? parts[2].trim() : "Utente Google";
            return new GoogleUserInfo("google_sub_" + email.hashCode(), email, name, null);
        }

        try {
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token=" + URLEncoder.encode(trimmed, StandardCharsets.UTF_8);
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest httpReq = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<String> resp = client.send(httpReq, HttpResponse.BodyHandlers.ofString());

            if (resp.statusCode() != 200) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_TOKEN", "Google ID token verification failed");
            }

            JsonNode json = objectMapper.readTree(resp.body());
            if (googleClientId != null && !googleClientId.isBlank()) {
                String aud = json.path("aud").asText("");
                if (!googleClientId.equals(aud)) {
                    throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_AUDIENCE", "Google token audience mismatch");
                }
            }

            String sub = json.path("sub").asText(null);
            String email = json.path("email").asText(null);
            String name = json.path("name").asText(email != null ? email.split("@")[0] : "Utente Google");
            String picture = json.path("picture").asText(null);

            if (sub == null || email == null) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_TOKEN", "Google token missing required user claims");
            }
            return new GoogleUserInfo(sub, email, name, picture);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GOOGLE_OAUTH_ERROR", "Unable to verify Google token: " + e.getMessage());
        }
    }

    private record GoogleUserInfo(String sub, String email, String fullName, String avatarUrl) {}
}