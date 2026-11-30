package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.AuthDtos.*;
import com.trentoviva.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMe(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(authService.getMyProfile(userId));
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateMe(Authentication auth, @RequestBody UpdateUserRequest request) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(authService.updateMyProfile(userId, request));
    }

    @PostMapping("/me/roles")
    public ResponseEntity<AuthResponse> enableRole(Authentication auth, @Valid @RequestBody EnableRoleRequest request) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(authService.enableRole(userId, request));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteMe(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        authService.deleteMyAccount(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<PublicUserProfileResponse> getPublicUser(@PathVariable Long id) {
        return ResponseEntity.ok(authService.getPublicProfile(id));
    }
}