package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.BookingDtos.*;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.*;
import com.trentoviva.backend.repository.BookingRepository;
import com.trentoviva.backend.repository.ReviewRepository;
import com.trentoviva.backend.repository.SpaceRepository;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookingService {

    private static final double CREATOR_FEE_RATE = 0.10;
    private static final double LANDLORD_FEE_RATE = 0.05;
    private static final int MAX_BOOKING_DAYS = 30;

    private final BookingRepository bookingRepository;
    private final SpaceRepository spaceRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final PaymentService paymentService;

    public BookingService(
            BookingRepository bookingRepository,
            SpaceRepository spaceRepository,
            UserRepository userRepository,
            ReviewRepository reviewRepository,
            PaymentService paymentService
    ) {
        this.bookingRepository = bookingRepository;
        this.spaceRepository = spaceRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.paymentService = paymentService;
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

    public List<BookingResponse> listMyBookings(Long userId, UserRole role) {
        List<Booking> bookings = (role == UserRole.LANDLORD)
                ? bookingRepository.findByLandlordId(userId)
                : bookingRepository.findByCreatorId(userId);

        return bookings.stream().map(b -> toResponse(b, userId)).toList();
    }

    public BookingResponse getBookingDetails(Long bookingId, Long requesterId, UserRole role) {
        Booking booking = loadAuthorizedBooking(bookingId, requesterId, role);
        return toResponse(booking, requesterId);
    }

    public ContractPreviewResponse getContractPreview(Long bookingId, Long requesterId, UserRole role) {
        loadAuthorizedBooking(bookingId, requesterId, role);
        Contract contract = bookingRepository.findContractByBookingId(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CONTRACT_NOT_FOUND", "Contract not found"));
        return new ContractPreviewResponse(bookingId, contract.getContractText(), contract.isAcceptedByCreator());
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

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_BOOKING_STATE", "Contract can only be accepted while booking is PENDING_PAYMENT");
        }

        bookingRepository.acceptContract(bookingId, ipAddress != null ? ipAddress : "unknown");
        Booking updated = bookingRepository.findById(bookingId).orElseThrow();
        return toResponse(updated, creatorId);
    }

    public byte[] generateBookingDocumentPdf(Long bookingId, Long requesterId, UserRole role) {
        Booking booking = loadAuthorizedBooking(bookingId, requesterId, role);
        Contract contract = bookingRepository.findContractByBookingId(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CONTRACT_NOT_FOUND", "Contract not found"));

        String content = "TrentoViva - Documento Ufficiale Prenotazione #" + booking.getId()
                + " | Stato: " + booking.getStatus().name()
                + " | Periodo: " + booking.getStartDate() + " - " + booking.getEndDate()
                + " | Totale: EUR " + String.format("%.2f", booking.getTotalCreatorPaid())
                + " | Contratto accettato: " + (contract.isAcceptedByCreator() ? "SI" : "NO");

        return buildSimplePdf(content);
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long requesterId, UserRole role, String reason) {
        Booking booking = loadAuthorizedBooking(bookingId, requesterId, role);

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
        Booking updated = bookingRepository.findById(bookingId).orElseThrow();
        return toResponse(updated, requesterId);
    }

    private Booking loadAuthorizedBooking(Long bookingId, Long requesterId, UserRole role) {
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

    private String buildContractDraft(Booking b, Space s, User landlord, User creator) {
        return String.format("""
                CONTRATTO DI LOCAZIONE COMMERCIALE TEMPORANEA (POP-UP STORE)
                Comune di Trento — Piattaforma TrentoViva

                LOCATORE: %s (CF/P.IVA: %s)
                CONDUTTORE (CREATOR): %s (CF/P.IVA: %s)
                IMMOBILE: %s — %s (Categoria catastale: %s, Superficie: %.1f mq)
                DURATA: dal %s al %s (%d giorni)
                CORRISPETTIVO BASE: EUR %.2f (Commissione piattaforma Creator: EUR %.2f, Totale: EUR %.2f)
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

    public static byte[] buildSimplePdf(String text) {
        String safeText = text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
        String stream = "BT /F1 11 Tf 40 750 Td (" + safeText + ") Tj ET";
        byte[] streamBytes = stream.getBytes(StandardCharsets.ISO_8859_1);

        List<String> objects = List.of(
                "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
                "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
                "4 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n" + stream + "\nendstream\nendobj\n",
                "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        );

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        for (String obj : objects) {
            offsets.add(pdf.length());
            pdf.append(obj);
        }
        int xrefPos = pdf.length();
        pdf.append("xref\n0 ").append(objects.size() + 1).append("\n");
        pdf.append("0000000000 65535 f \n");
        for (int off : offsets) {
            pdf.append(String.format("%010d 00000 n \n", off));
        }
        pdf.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n");
        pdf.append("startxref\n").append(xrefPos).append("\n%%EOF");
        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }
}
