package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.ReviewDtos.ReviewRequest;
import com.trentoviva.backend.dto.ReviewDtos.ReviewResponse;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.*;
import com.trentoviva.backend.repository.BookingRepository;
import com.trentoviva.backend.repository.ReviewRepository;
import com.trentoviva.backend.repository.SpaceRepository;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final SpaceRepository spaceRepository;
    private final UserRepository userRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            BookingRepository bookingRepository,
            SpaceRepository spaceRepository,
            UserRepository userRepository
    ) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.spaceRepository = spaceRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ReviewResponse createReview(Long bookingId, Long authorId, ReviewRequest req) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        Space space = spaceRepository.findById(booking.getSpaceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        if (booking.getStatus() != BookingStatus.PAID && booking.getStatus() != BookingStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "BOOKING_NOT_ELIGIBLE", "Reviews can only be submitted for PAID or COMPLETED bookings");
        }

        boolean isCreator = booking.getCreatorId().equals(authorId);
        boolean isLandlord = space.getLandlordId().equals(authorId);

        if (!isCreator && !isLandlord) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the creator or landlord of this booking can submit a review");
        }

        if (reviewRepository.existsByBookingAndAuthor(booking.getId(), authorId)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_REVIEW", "You have already reviewed this booking");
        }

        UserRole authorRole = isCreator ? UserRole.CREATOR : UserRole.LANDLORD;
        Long targetUserId = isCreator ? space.getLandlordId() : booking.getCreatorId();

        Review review = new Review();
        review.setBookingId(booking.getId());
        review.setAuthorId(authorId);
        review.setTargetUserId(targetUserId);
        review.setSpaceId(space.getId());
        review.setAuthorRole(authorRole);
        review.setRating(req.rating());
        review.setComment(req.comment() != null ? req.comment().trim() : null);
        review.setPublicReview(req.isPublic() == null || req.isPublic());

        Review saved = reviewRepository.save(review);
        Review reloaded = reviewRepository.findById(saved.getId()).orElse(saved);
        return toResponse(reloaded);
    }

    public List<ReviewResponse> getSpaceReviews(Long spaceId, Long requesterId) {
        return reviewRepository.findBySpaceId(spaceId)
                .stream()
                .filter(r -> r.isPublicReview()
                        || (requesterId != null && (r.getAuthorId().equals(requesterId) || r.getTargetUserId().equals(requesterId))))
                .map(this::toResponse)
                .toList();
    }

    public List<ReviewResponse> getGivenReviews(Long userId) {
        return reviewRepository.findGivenByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ReviewResponse> getReceivedReviews(Long userId) {
        return reviewRepository.findReceivedByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ReviewResponse toResponse(Review r) {
        User author = userRepository.findById(r.getAuthorId()).orElse(null);
        Space space = spaceRepository.findById(r.getSpaceId()).orElse(null);

        return new ReviewResponse(
                r.getId(),
                r.getBookingId(),
                r.getAuthorId(),
                author != null ? author.getFullName() : "Utente TrentoViva",
                r.getAuthorRole(),
                r.getTargetUserId(),
                r.getSpaceId(),
                space != null ? space.getTitle() : "Spazio TrentoViva",
                r.getRating(),
                r.getComment(),
                r.isPublicReview(),
                r.getCreatedAt()
        );
    }
}
