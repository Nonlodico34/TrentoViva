package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.SpaceDtos.*;
import com.trentoviva.backend.model.MediaType;
import com.trentoviva.backend.model.SpaceCategory;
import com.trentoviva.backend.service.SpaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/spaces")
public class SpaceController {

    private final SpaceService spaceService;

    public SpaceController(SpaceService spaceService) {
        this.spaceService = spaceService;
    }

    @GetMapping
    public ResponseEntity<List<SpaceResponse>> listSpaces(
            @RequestParam(required = false) Double minArea,
            @RequestParam(required = false) Double maxArea,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) SpaceCategory category,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        return ResponseEntity.ok(
                spaceService.listPublicSpaces(minArea, maxArea, maxPrice, category, startDate, endDate)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<SpaceResponse> getSpace(@PathVariable Long id) {
        return ResponseEntity.ok(spaceService.getSpaceDetails(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('LANDLORD')")
    public ResponseEntity<SpaceResponse> createSpace(
            Authentication auth,
            @Valid @RequestBody SpaceRequest request
    ) {
        Long landlordId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(spaceService.createSpace(landlordId, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('LANDLORD')")
    public ResponseEntity<SpaceResponse> updateSpace(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody SpaceRequest request
    ) {
        Long landlordId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(spaceService.updateSpace(id, landlordId, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('LANDLORD')")
    public ResponseEntity<Void> deleteSpace(
            @PathVariable Long id,
            Authentication auth
    ) {
        Long landlordId = (Long) auth.getPrincipal();
        spaceService.deleteSpace(id, landlordId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/media", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('LANDLORD')")
    public ResponseEntity<SpaceMediaResponse> uploadMedia(
            @PathVariable Long id,
            Authentication auth,
            @RequestPart("file") MultipartFile file,
            @RequestParam("mediaType") MediaType mediaType
    ) {
        Long landlordId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(spaceService.uploadMedia(id, landlordId, mediaType, file));
    }

    @DeleteMapping("/{id}/media/{mediaId}")
    @PreAuthorize("hasRole('LANDLORD')")
    public ResponseEntity<Void> deleteMedia(
            @PathVariable Long id,
            @PathVariable Long mediaId,
            Authentication auth
    ) {
        Long landlordId = (Long) auth.getPrincipal();
        spaceService.deleteMedia(id, mediaId, landlordId);
        return ResponseEntity.noContent().build();
    }
}
