package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.AuthDtos.*;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.User;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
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
        return new PublicUserProfileResponse(user.getId(), user.getFullName(), user.getAvatarUrl(), user.getBio(), 0.0, 0);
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
}
