package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.SpaceDtos.*;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.*;
import com.trentoviva.backend.repository.SpaceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class SpaceService {

    private static final int MAX_PHOTOS_PER_SPACE = 10;
    private static final int MAX_FLOORPLANS_PER_SPACE = 10;
    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_PHOTO_EXTS = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> ALLOWED_PHOTO_MIMES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Set<String> ALLOWED_DOC_EXTS = Set.of(".pdf");
    private static final Set<String> ALLOWED_DOC_MIMES = Set.of("application/pdf");

    private final SpaceRepository spaceRepository;
    private final Path uploadRoot;

    public SpaceService(
            SpaceRepository spaceRepository,
            @Value("${app.upload.dir:uploads}") String uploadDir
    ) {
        this.spaceRepository = spaceRepository;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public List<SpaceResponse> listPublicSpaces(
            Double minArea,
            Double maxArea,
            Double maxPrice,
            SpaceCategory category,
            String startDate,
            String endDate
    ) {
        return spaceRepository.findValidatedSpaces(minArea, maxArea, maxPrice, category, startDate, endDate)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public SpaceResponse getSpaceDetails(Long id) {
        Space space = spaceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));
        return toResponse(space);
    }

    public SpaceResponse createSpace(Long landlordId, SpaceRequest req) {
        Space space = new Space();
        space.setLandlordId(landlordId);
        space.setTitle(req.title());
        space.setDescription(req.description());
        space.setAddress(req.address());
        space.setNeighborhood(req.neighborhood());
        space.setLatitude(req.latitude());
        space.setLongitude(req.longitude());
        space.setAreaSqm(req.areaSqm());
        space.setDailyPrice(req.dailyPrice());
        space.setCategory(req.category());
        space.setStatus(SpaceStatus.PENDING_VALIDATION);

        Space saved = spaceRepository.save(space);
        return toResponse(saved);
    }

    public SpaceResponse updateSpace(Long spaceId, Long landlordId, SpaceRequest req) {
        Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        if (!space.getLandlordId().equals(landlordId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only modify your own spaces");
        }

        space.setTitle(req.title());
        space.setDescription(req.description());
        space.setAddress(req.address());
        space.setNeighborhood(req.neighborhood());
        space.setLatitude(req.latitude());
        space.setLongitude(req.longitude());
        space.setAreaSqm(req.areaSqm());
        space.setDailyPrice(req.dailyPrice());
        space.setCategory(req.category());

        if (space.getStatus() == SpaceStatus.REJECTED) {
            space.setStatus(SpaceStatus.PENDING_VALIDATION);
            space.setRejectionReason(null);
        } else if (req.suspended() != null) {
            if (req.suspended() && space.getStatus() == SpaceStatus.FREE) {
                space.setStatus(SpaceStatus.SUSPENDED);
            } else if (!req.suspended() && space.getStatus() == SpaceStatus.SUSPENDED) {
                space.setStatus(SpaceStatus.FREE);
            }
        }

        spaceRepository.update(space);
        return getSpaceDetails(spaceId);
    }

    public void deleteSpace(Long spaceId, Long landlordId) {
        Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        if (!space.getLandlordId().equals(landlordId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only delete your own spaces");
        }

        if (spaceRepository.hasActiveOrFutureBookings(spaceId)) {
            throw new ApiException(HttpStatus.CONFLICT, "SPACE_HAS_ACTIVE_BOOKINGS", "Cannot delete space with active or upcoming bookings");
        }

        spaceRepository.deleteById(spaceId);
    }

    public SpaceMediaResponse uploadMedia(Long spaceId, Long landlordId, MediaType mediaType, MultipartFile file) {
        Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        if (!space.getLandlordId().equals(landlordId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only upload media to your own spaces");
        }

        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Uploaded file is empty");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_TOO_LARGE", "Maximum file size is 10MB");
        }

        if (mediaType == MediaType.PHOTO && spaceRepository.countMediaBySpaceAndType(spaceId, MediaType.PHOTO) >= MAX_PHOTOS_PER_SPACE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MAX_PHOTOS_EXCEEDED", "Maximum 10 photos allowed per space");
        }

        if (mediaType == MediaType.FLOORPLAN_DOC && spaceRepository.countMediaBySpaceAndType(spaceId, MediaType.FLOORPLAN_DOC) >= MAX_FLOORPLANS_PER_SPACE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MAX_FLOORPLANS_EXCEEDED", "Maximum 10 floorplan documents allowed per space");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        String ext = "";
        int dotIdx = originalName.lastIndexOf('.');
        if (dotIdx >= 0) {
            ext = originalName.substring(dotIdx).replaceAll("[^a-zA-Z0-9.]", "").toLowerCase(Locale.ROOT);
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT).trim() : "";

        if (mediaType == MediaType.PHOTO) {
            if (!ALLOWED_PHOTO_EXTS.contains(ext) || !ALLOWED_PHOTO_MIMES.contains(contentType)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_FILE_TYPE", "Photos must be JPG, JPEG, PNG, or WEBP");
            }
        } else if (mediaType == MediaType.FLOORPLAN_DOC) {
            if (!ALLOWED_DOC_EXTS.contains(ext) || !ALLOWED_DOC_MIMES.contains(contentType)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_FILE_TYPE", "Floorplan documents must be PDF");
            }
        }

        String storedFileName = UUID.randomUUID() + ext;
        Path spaceDir = uploadRoot.resolve("spaces").resolve(String.valueOf(spaceId));

        try {
            Files.createDirectories(spaceDir);
            Files.copy(file.getInputStream(), spaceDir.resolve(storedFileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "UPLOAD_FAILED", "Failed to store uploaded file");
        }

        SpaceMedia media = new SpaceMedia();
        media.setSpaceId(spaceId);
        media.setMediaType(mediaType);
        media.setFileUrl("/uploads/spaces/" + spaceId + "/" + storedFileName);
        media.setFileSizeBytes(file.getSize());

        SpaceMedia saved = spaceRepository.saveMedia(media);
        return new SpaceMediaResponse(saved.getId(), saved.getMediaType(), saved.getFileUrl());
    }

    public void deleteMedia(Long spaceId, Long mediaId, Long landlordId) {
        Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        if (!space.getLandlordId().equals(landlordId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only delete media from your own spaces");
        }

        SpaceMedia media = spaceRepository.findMediaById(mediaId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Media not found"));

        if (!media.getSpaceId().equals(spaceId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MEDIA_MISMATCH", "Media does not belong to this space");
        }

        spaceRepository.deleteMediaById(mediaId);

        String fileUrl = media.getFileUrl();
        if (fileUrl != null && fileUrl.startsWith("/uploads/")) {
            String relativePath = fileUrl.substring("/uploads/".length());
            Path filePath = uploadRoot.resolve(relativePath).normalize();
            if (filePath.startsWith(uploadRoot)) {
                try {
                    Files.deleteIfExists(filePath);
                } catch (IOException ignored) {
                }
            }
        }
    }

    public List<SpaceResponse> listPendingSpaces() {
        return spaceRepository.findByStatus(SpaceStatus.PENDING_VALIDATION)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public SpaceResponse validateSpace(Long spaceId, ValidationRequest req) {
        spaceRepository.findById(spaceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        if (!req.approved() && (req.rejectionReason() == null || req.rejectionReason().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "REJECTION_REASON_REQUIRED", "Rejection reason is required when rejecting a space");
        }

        SpaceStatus targetStatus = req.approved() ? SpaceStatus.FREE : SpaceStatus.REJECTED;
        String reason = req.approved() ? null : req.rejectionReason().trim();

        spaceRepository.updateValidationStatus(spaceId, targetStatus, reason);
        return getSpaceDetails(spaceId);
    }

    private SpaceResponse toResponse(Space s) {
        List<SpaceMediaResponse> mediaList = spaceRepository.findMediaBySpaceId(s.getId())
                .stream()
                .map(m -> new SpaceMediaResponse(m.getId(), m.getMediaType(), m.getFileUrl()))
                .toList();

        List<BookedDateRange> bookedRanges = spaceRepository.findBookedRanges(s.getId());
        double avgRating = spaceRepository.getAverageRating(s.getId());

        return new SpaceResponse(
                s.getId(),
                s.getLandlordId(),
                s.getTitle(),
                s.getDescription(),
                s.getAddress(),
                s.getNeighborhood(),
                s.getLatitude(),
                s.getLongitude(),
                s.getAreaSqm(),
                s.getDailyPrice(),
                s.getCategory(),
                s.getStatus(),
                s.getRejectionReason(),
                mediaList,
                bookedRanges,
                avgRating
        );
    }
}
