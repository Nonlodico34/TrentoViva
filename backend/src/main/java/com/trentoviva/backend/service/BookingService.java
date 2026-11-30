package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.BookingDtos.*;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.*;
import com.trentoviva.backend.repository.BookingRepository;
import com.trentoviva.backend.repository.EventRepository;
import com.trentoviva.backend.repository.ReviewRepository;
import com.trentoviva.backend.repository.SpaceRepository;
import com.trentoviva.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final double CREATOR_FEE_RATE = 0.10;
    private static final double LANDLORD_FEE_RATE = 0.05;
    private static final int MAX_BOOKING_DAYS = 30;

    private final BookingRepository bookingRepository;
    private final SpaceRepository spaceRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final EventRepository eventRepository;
    private final PaymentService paymentService;
    private final DocumentTemplateService templateService;
    private final PasswordEncoder passwordEncoder;

    public BookingService(
            BookingRepository bookingRepository,
            SpaceRepository spaceRepository,
            UserRepository userRepository,
            ReviewRepository reviewRepository,
            EventRepository eventRepository,
            PaymentService paymentService,
            DocumentTemplateService templateService,
            PasswordEncoder passwordEncoder
    ) {
        this.bookingRepository = bookingRepository;
        this.spaceRepository = spaceRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.eventRepository = eventRepository;
        this.paymentService = paymentService;
        this.templateService = templateService;
        this.passwordEncoder = passwordEncoder;
    }

    public QuoteResponse calculateQuote(QuoteRequest req) {
        Space space = spaceRepository.findById(req.spaceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        LocalDate[] range = parseAndValidateRange(req.startDate(), req.endDate());
        boolean available = space.getStatus() == SpaceStatus.FREE
                && !bookingRepository.existsOverlappingBooking(space.getId(), range[0].toString(), range[1].toString());

        if (!available) {
            throw new ApiException(HttpStatus.CONFLICT, "DATES_UNAVAILABLE", "Selected dates overlap with an existing booking");
        }

        int totalDays = (int) ChronoUnit.DAYS.between(range[0], range[1]) + 1;
        double baseAmount = round2(space.getDailyPrice() * totalDays);
        double creatorFee = round2(baseAmount * CREATOR_FEE_RATE);
        double landlordFee = round2(baseAmount * LANDLORD_FEE_RATE);
        double totalChargedAmount = round2(baseAmount + creatorFee);
        double landlordNetPayout = round2(baseAmount - landlordFee);

        return new QuoteResponse(
                true,
                totalDays,
                baseAmount,
                creatorFee,
                landlordFee,
                totalChargedAmount,
                landlordNetPayout
        );
    }

    @Transactional
    public synchronized BookingResponse createBooking(Long creatorId, QuoteRequest req) {
        Space space = spaceRepository.findById(req.spaceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        if (space.getStatus() != SpaceStatus.FREE) {
            throw new ApiException(HttpStatus.CONFLICT, "SPACE_NOT_AVAILABLE", "Space is not approved or currently suspended");
        }

        if (space.getLandlordId().equals(creatorId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SELF_BOOKING_NOT_ALLOWED", "You cannot book your own space");
        }

        bookingRepository.expireStalePendingBookings();
        LocalDate[] range = parseAndValidateRange(req.startDate(), req.endDate());
        String startStr = range[0].toString();
        String endStr = range[1].toString();

        if (bookingRepository.existsOverlappingBooking(space.getId(), startStr, endStr)) {
            throw new ApiException(HttpStatus.CONFLICT, "DATES_UNAVAILABLE", "Selected dates overlap with an existing booking");
        }

        QuoteResponse quote = calculateQuote(req);

        Booking booking = new Booking();
        booking.setSpaceId(space.getId());
        booking.setCreatorId(creatorId);
        booking.setStartDate(startStr);
        booking.setEndDate(endStr);
        booking.setTotalDays(quote.totalDays());
        booking.setBaseRentAmount(quote.baseAmount());
        booking.setCreatorFeeAmount(quote.creatorFee());
        booking.setLandlordFeeAmount(quote.landlordFee());
        booking.setTotalCreatorPaid(quote.totalChargedAmount());
        booking.setNetLandlordPayout(quote.landlordNetPayout());
        booking.setStatus(BookingStatus.PENDING_PAYMENT);

        Booking saved = bookingRepository.save(booking);

        User creator = userRepository.findById(creatorId).orElseThrow();
        User landlord = userRepository.findById(space.getLandlordId()).orElseThrow();

        String contractText = buildContractDraft(saved, space, landlord, creator);
        Contract contract = new Contract();
        contract.setBookingId(saved.getId());
        contract.setContractText(contractText);
        bookingRepository.saveContract(contract);

        return toResponse(saved, creatorId);
    }

    public List<BookingResponse> listMyBookings(Long userId, Set<UserRole> roles, UserRole asRole) {
        if (asRole == UserRole.LANDLORD) {
            return bookingRepository.findByLandlordId(userId).stream().map(b -> toResponse(b, userId)).toList();
        }
        if (asRole == UserRole.CREATOR) {
            return bookingRepository.findByCreatorId(userId).stream().map(b -> toResponse(b, userId)).toList();
        }

        Map<Long, Booking> merged = new LinkedHashMap<>();
        if (roles.contains(UserRole.CREATOR)) {
            for (Booking b : bookingRepository.findByCreatorId(userId)) {
                merged.put(b.getId(), b);
            }
        }
        if (roles.contains(UserRole.LANDLORD)) {
            for (Booking b : bookingRepository.findByLandlordId(userId)) {
                merged.put(b.getId(), b);
            }
        }
        if (merged.isEmpty()) {
            for (Booking b : bookingRepository.findByCreatorId(userId)) {
                merged.put(b.getId(), b);
            }
        }

        return new ArrayList<>(merged.values()).stream().map(b -> toResponse(b, userId)).toList();
    }

    public BookingResponse getBookingDetails(Long bookingId, Long requesterId, Set<UserRole> roles) {
        Booking booking = loadAuthorizedBooking(bookingId, requesterId, roles);
        return toResponse(booking, requesterId);
    }

    public ContractPreviewResponse getContractPreview(Long bookingId, Long requesterId, Set<UserRole> roles) {
        loadAuthorizedBooking(bookingId, requesterId, roles);
        Contract contract = bookingRepository.findContractByBookingId(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CONTRACT_NOT_FOUND", "Contract not found"));
        return new ContractPreviewResponse(bookingId, contract.getContractText(), contract.isAcceptedByCreator());
    }

    @Transactional
    public ContractOtpResponse requestContractOtp(Long bookingId, Long creatorId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCreatorId().equals(creatorId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the booking creator can request contract OTP");
        }

        if (bookingRepository.isBookingExpired(bookingId)) {
            bookingRepository.expireStalePendingBookings();
            throw new ApiException(HttpStatus.CONFLICT, "BOOKING_EXPIRED", "Booking payment window has expired");
        }

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE", "OTP can only be requested while booking is PENDING_PAYMENT");
        }

        String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        bookingRepository.saveContractOtpHash(bookingId, passwordEncoder.encode(otp));
        log.info("[TrentoViva OTP] Contract OTP generated for bookingId={}: {}", bookingId, otp);

        return new ContractOtpResponse(
                bookingId,
                "Codice OTP inviato con successo. Inseriscilo per firmare digitalmente il contratto.",
                otp
        );
    }

    @Transactional
    public BookingResponse acceptContract(Long bookingId, Long creatorId, ContractAcceptRequest req, String ipAddress) {
        if (req == null || !Boolean.TRUE.equals(req.accepted())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CONTRACT_ACCEPTANCE_REQUIRED", "accepted must be true");
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCreatorId().equals(creatorId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the booking creator can accept the contract");
        }

        if (bookingRepository.isBookingExpired(bookingId)) {
            bookingRepository.expireStalePendingBookings();
            throw new ApiException(HttpStatus.CONFLICT, "BOOKING_EXPIRED", "Booking payment window has expired");
        }

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE", "Contract can only be accepted while booking is PENDING_PAYMENT");
        }

        Contract contract = bookingRepository.findContractByBookingId(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CONTRACT_NOT_FOUND", "Contract not found"));

        if (contract.getOtpCodeHash() != null && !contract.getOtpCodeHash().isBlank()) {
            if (req.otpCode() == null || !passwordEncoder.matches(req.otpCode().trim(), contract.getOtpCodeHash())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_OTP", "Invalid or missing contract signature OTP code");
            }
        }

        bookingRepository.acceptContract(bookingId, ipAddress != null ? ipAddress : "unknown");
        Booking updated = bookingRepository.findById(bookingId).orElseThrow();
        return toResponse(updated, creatorId);
    }

    public byte[] generateBookingDocumentPdf(Long bookingId, Long requesterId, Set<UserRole> roles) {
        Booking booking = loadAuthorizedBooking(bookingId, requesterId, roles);
        Contract contract = bookingRepository.findContractByBookingId(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CONTRACT_NOT_FOUND", "Contract not found"));

        String acceptanceStatus = contract.isAcceptedByCreator()
                ? String.format("Accettato (%s - IP %s)",
                        contract.getAcceptedAt() != null ? contract.getAcceptedAt() : "N/D",
                        contract.getCreatorIpAddress() != null ? contract.getCreatorIpAddress() : "N/D")
                : "Non ancora accettato";

        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("bookingId", String.valueOf(booking.getId()));
        vars.put("status", booking.getStatus().name());
        vars.put("startDate", booking.getStartDate());
        vars.put("endDate", booking.getEndDate());
        vars.put("totalDays", String.valueOf(booking.getTotalDays()));
        vars.put("baseRentAmount", fmtMoney(booking.getBaseRentAmount()));
        vars.put("creatorFeeAmount", fmtMoney(booking.getCreatorFeeAmount()));
        vars.put("totalCreatorPaid", fmtMoney(booking.getTotalCreatorPaid()));
        vars.put("netLandlordPayout", fmtMoney(booking.getNetLandlordPayout()));
        vars.put("stripePaymentIntentId", booking.getStripePaymentIntentId() != null ? booking.getStripePaymentIntentId() : "N/D");
        vars.put("acceptanceStatus", acceptanceStatus);
        vars.put("contractText", templateService.htmlToPlainText(contract.getContractText()));

        return templateService.renderPdfFromTemplate("documents/booking-summary.html", vars);
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long requesterId, Set<UserRole> roles, String reason) {
        Booking booking = loadAuthorizedBooking(bookingId, requesterId, roles);

        if (booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.REFUNDED
                || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE", "Booking cannot be cancelled in its current state");
        }

        LocalDate start = LocalDate.parse(booking.getStartDate());
        if (!LocalDate.now().isBefore(start.minusDays(2))) {
            throw new ApiException(HttpStatus.CONFLICT, "CANCELLATION_WINDOW_EXPIRED", "Bookings can only be cancelled at least 48 hours before the start date");
        }

        String finalReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Cancelled by user";
        if (booking.getStatus() == BookingStatus.PAID) {
            paymentService.refundPaymentIntent(booking.getStripePaymentIntentId());
            bookingRepository.refundBooking(bookingId, finalReason);
        } else {
            bookingRepository.cancelBooking(bookingId, finalReason);
        }
        eventRepository.deactivateByBookingId(bookingId);
        Booking updated = bookingRepository.findById(bookingId).orElseThrow();
        return toResponse(updated, requesterId);
    }

    private Booking loadAuthorizedBooking(Long bookingId, Long requesterId, Set<UserRole> roles) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        Space space = spaceRepository.findById(booking.getSpaceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        boolean isCreator = booking.getCreatorId().equals(requesterId);
        boolean isLandlord = space.getLandlordId().equals(requesterId);
        boolean isAdmin = roles.contains(UserRole.ADMIN);

        if (!isCreator && !isLandlord && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this booking");
        }
        return booking;
    }

    private LocalDate[] parseAndValidateRange(String startStr, String endStr) {
        try {
            LocalDate start = LocalDate.parse(startStr);
            LocalDate end = LocalDate.parse(endStr);
            if (start.isBefore(LocalDate.now())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATES", "Start date cannot be in the past");
            }
            if (end.isBefore(start)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATES", "End date must be on or after start date");
            }
            long days = ChronoUnit.DAYS.between(start, end) + 1;
            if (days > MAX_BOOKING_DAYS) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "MAX_DURATION_EXCEEDED", "Flash lease duration cannot exceed 30 days");
            }
            return new LocalDate[]{start, end};
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_FORMAT", "Dates must follow YYYY-MM-DD format");
        }
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String fmtMoney(double value) {
        return String.format(Locale.ITALIAN, "%.2f", value);
    }

    private String buildContractDraft(Booking b, Space s, User landlord, User creator) {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("landlordName", landlord.getFullName());
        vars.put("landlordTaxCode", landlord.getTaxCodeOrVat() != null ? landlord.getTaxCodeOrVat() : "N/D");
        vars.put("landlordEmail", landlord.getEmail());
        vars.put("creatorName", creator.getFullName());
        vars.put("creatorTaxCode", creator.getTaxCodeOrVat() != null ? creator.getTaxCodeOrVat() : "N/D");
        vars.put("creatorEmail", creator.getEmail());
        vars.put("spaceTitle", s.getTitle());
        vars.put("spaceAddress", s.getAddress());
        vars.put("spaceCategory", s.getCategory().name());
        vars.put("spaceAreaSqm", String.format(Locale.ITALIAN, "%.1f", s.getAreaSqm()));
        vars.put("startDate", b.getStartDate());
        vars.put("endDate", b.getEndDate());
        vars.put("totalDays", String.valueOf(b.getTotalDays()));
        vars.put("baseRentAmount", fmtMoney(b.getBaseRentAmount()));
        vars.put("creatorFeeAmount", fmtMoney(b.getCreatorFeeAmount()));
        vars.put("totalCreatorPaid", fmtMoney(b.getTotalCreatorPaid()));
        vars.put("landlordFeeAmount", fmtMoney(b.getLandlordFeeAmount()));
        vars.put("netLandlordPayout", fmtMoney(b.getNetLandlordPayout()));

        String html = templateService.renderTemplate("contracts/flash-lease.html", vars);
        return templateService.htmlToPlainText(html);
    }

    private BookingResponse toResponse(Booking b, Long requesterId) {
        boolean eligibleStatus = b.getStatus() == BookingStatus.COMPLETED;
        boolean canReview = eligibleStatus && !reviewRepository.existsByBookingAndAuthor(b.getId(), requesterId);

        return new BookingResponse(
                b.getId(),
                b.getSpaceId(),
                b.getCreatorId(),
                b.getStartDate(),
                b.getEndDate(),
                b.getTotalDays(),
                b.getTotalCreatorPaid(),
                b.getNetLandlordPayout(),
                b.getStatus(),
                canReview
        );
    }
}