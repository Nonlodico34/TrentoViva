package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.SpaceDtos.SpaceResponse;
import com.trentoviva.backend.dto.SpaceDtos.ValidationRequest;
import com.trentoviva.backend.service.SpaceService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/spaces")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSpaceController {

    private final SpaceService spaceService;

    public AdminSpaceController(SpaceService spaceService) {
        this.spaceService = spaceService;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<SpaceResponse>> listPendingSpaces() {
        return ResponseEntity.ok(spaceService.listPendingSpaces());
    }

    @PatchMapping("/{id}/validate")
    public ResponseEntity<SpaceResponse> validateSpace(
            @PathVariable Long id,
            @Valid @RequestBody ValidationRequest request
    ) {
        return ResponseEntity.ok(spaceService.validateSpace(id, request));
    }
}


