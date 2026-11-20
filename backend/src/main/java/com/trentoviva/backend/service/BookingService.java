package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.BookingDtos.*;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.*;
import com.trentoviva.backend.repository.BookingRepository;
import com.trentoviva.backend.repository.SpaceRepository;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BookingService {

    private static final double CREATOR_FEE_RATE = 0.10;
    private static final double LANDLORD_FEE_RATE = 0.05;

    private final BookingRepository bookingRepository;
    private final SpaceRepository spaceRepository;
    private final UserRepository userRepository;

    public BookingService(
            BookingRepository bookingRepository,
            SpaceRepository spaceRepository,
            UserRepository userRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.spaceRepository = spaceRepository;
        this.userRepository = userRepository;
    }

    public QuoteResponse calculateQuote(QuoteRequest req) {
        Space space = spaceRepository.findById(req.spaceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        LocalDate[] range = parseAndValidateRange(req.startDate(), req.endDate());
        int totalDays = (int) ChronoUnit.DAYS.between(range[0], range[1]) + 1;

        double baseRent = round2(space.getDailyPrice() * totalDays);
        double creatorFee = round2(baseRent * CREATOR_FEE_RATE);
        double totalCreatorPaid = round2(baseRent + creatorFee);
        double landlordFee = round2(baseRent * LANDLORD_FEE_RATE);
        double netLandlordPayout = round2(baseRent - landlordFee);

        return new QuoteResponse(
                space.getId(),
                range[0].toString(),
                range[1].toString(),
                totalDays,
                space.getDailyPrice(),
                baseRent,
                creatorFee,
                totalCreatorPaid,
                landlordFee,
                netLandlordPayout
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
        booking.setBaseRentAmount(quote.baseRentAmount());
        booking.setCreatorFeeAmount(quote.creatorFeeAmount());
        booking.setLandlordFeeAmount(quote.landlordFeeAmount());
        booking.setTotalCreatorPaid(quote.totalCreatorPaid());
        booking.setNetLandlordPayout(quote.netLandlordPayout());
        booking.setStatus(BookingStatus.PENDING_PAYMENT);

        Booking saved = bookingRepository.save(booking);

        User creator = userRepository.findById(creatorId).orElseThrow();
        User landlord = userRepository.findById(space.getLandlordId()).orElseThrow();

        String contractText = buildContractDraft(saved, space, landlord, creator);
        Contract contract = new Contract();
        contract.setBookingId(saved.getId());
        contract.setContractText(contractText);
        bookingRepository.saveContract(contract);

        return getBookingDetails(saved.getId(), creatorId, UserRole.CREATOR);
    }

    public List<BookingResponse> listMyBookings(Long userId, UserRole role) {
        List<Booking> bookings = (role == UserRole.LANDLORD)
                ? bookingRepository.findByLandlordId(userId)
                : bookingRepository.findByCreatorId(userId);

        return bookings.stream().map(this::toResponse).toList();
    }

    public BookingResponse getBookingDetails(Long bookingId, Long requesterId, UserRole role) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        Space space = spaceRepository.findById(booking.getSpaceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        boolean isCreator = booking.getCreatorId().equals(requesterId);
        boolean isLandlord = space.getLandlordId().equals(requesterId);
        boolean isAdmin = role == UserRole.ADMIN;

        if (!isCreator && !isLandlord && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this booking");
        }

        return toResponse(booking, space);
    }

    @Transactional
    public BookingResponse acceptContract(Long bookingId, Long creatorId, String ipAddress) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCreatorId().equals(creatorId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the booking creator can accept the contract");
        }

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE", "Contract can only be accepted while booking is PENDING_PAYMENT");
        }

        bookingRepository.acceptContract(bookingId, ipAddress != null ? ipAddress : "unknown");
        return getBookingDetails(bookingId, creatorId, UserRole.CREATOR);
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long requesterId, UserRole role, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        Space space = spaceRepository.findById(booking.getSpaceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SPACE_NOT_FOUND", "Space not found"));

        boolean isCreator = booking.getCreatorId().equals(requesterId);
        boolean isLandlord = space.getLandlordId().equals(requesterId);

        if (!isCreator && !isLandlord) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the creator or landlord can cancel this booking");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE", "Booking cannot be cancelled in its current state");
        }

        LocalDate start = LocalDate.parse(booking.getStartDate());
        if (!LocalDate.now().isBefore(start.minusDays(2))) {
            throw new ApiException(HttpStatus.CONFLICT, "CANCELLATION_WINDOW_EXPIRED", "Bookings can only be cancelled at least 48 hours before the start date");
        }

        String finalReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Cancelled by user";
        bookingRepository.cancelBooking(bookingId, finalReason);
        return getBookingDetails(bookingId, requesterId, role);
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
            return new LocalDate[]{start, end};
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_FORMAT", "Dates must follow YYYY-MM-DD format");
        }
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String buildContractDraft(Booking b, Space s, User landlord, User creator) {
        return String.format("""
                CONTRATTO DI LOCAZIONE COMMERCIALE TEMPORANEA (POP-UP STORE)
                Comune di Trento — Piattaforma TrentoViva

                LOCATORE: %s (CF/P.IVA: %s)
                CONDUTTORE (CREATOR): %s (CF/P.IVA: %s)
                IMMOBILE: %s — %s (Categoria catastale: %s, Superficie: %.1f mq)
                DURATA: dal %s al %s (%d giorni)
                CORRISPETTIVO BASE: EUR %.2f (Commissione piattaforma Creator: EUR %.2f, Totale: EUR %.2f)

                Il Conduttore si impegna a utilizzare il locale esclusivamente per attività temporanea compatibile con la destinazione urbanistica e a riconsegnarlo nello stato in cui è stato ricevuto.
                """,
                landlord.getFullName(),
                landlord.getTaxCodeOrVat() != null ? landlord.getTaxCodeOrVat() : "N/D",
                creator.getFullName(),
                creator.getTaxCodeOrVat() != null ? creator.getTaxCodeOrVat() : "N/D",
                s.getTitle(),
                s.getAddress(),
                s.getCategory().name(),
                s.getAreaSqm(),
                b.getStartDate(),
                b.getEndDate(),
                b.getTotalDays(),
                b.getBaseRentAmount(),
                b.getCreatorFeeAmount(),
                b.getTotalCreatorPaid()
        );
    }

    private BookingResponse toResponse(Booking b) {
        Space space = spaceRepository.findById(b.getSpaceId()).orElse(null);
        return toResponse(b, space);
    }

    private BookingResponse toResponse(Booking b, Space space) {
        ContractResponse contractResp = bookingRepository.findContractByBookingId(b.getId())
                .map(c -> new ContractResponse(
                        c.getId(),
                        c.getBookingId(),
                        c.getContractText(),
                        c.isAcceptedByCreator(),
                        c.getAcceptedAt()
                ))
                .orElse(null);

        return new BookingResponse(
                b.getId(),
                b.getSpaceId(),
                space != null ? space.getTitle() : "Unknown Space",
                space != null ? space.getAddress() : "",
                b.getCreatorId(),
                space != null ? space.getLandlordId() : null,
                b.getStartDate(),
                b.getEndDate(),
                b.getTotalDays(),
                b.getBaseRentAmount(),
                b.getCreatorFeeAmount(),
                b.getLandlordFeeAmount(),
                b.getTotalCreatorPaid(),
                b.getNetLandlordPayout(),
                b.getStatus(),
                b.getStripePaymentIntentId(),
                b.getCancellationReason(),
                contractResp
        );
    }
}
