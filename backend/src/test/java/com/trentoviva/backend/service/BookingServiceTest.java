package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.BookingDtos.*;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.*;
import com.trentoviva.backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private SpaceRepository spaceRepository;
    @Mock private UserRepository userRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private EventRepository eventRepository;
    @Mock private PaymentService paymentService;
    @Mock private DocumentTemplateService templateService;

    private PasswordEncoder passwordEncoder;
    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        bookingService = new BookingService(
                bookingRepository,
                spaceRepository,
                userRepository,
                reviewRepository,
                eventRepository,
                paymentService,
                templateService,
                passwordEncoder
        );
    }

    private Space sampleFreeSpace(Long id, Long landlordId, double dailyPrice) {
        Space s = new Space();
        s.setId(id);
        s.setLandlordId(landlordId);
        s.setTitle("Bottega Centro");
        s.setAddress("Via Belenzani 1");
        s.setCategory(SpaceCategory.C1);
        s.setAreaSqm(45.0);
        s.setDailyPrice(dailyPrice);
        s.setStatus(SpaceStatus.FREE);
        return s;
    }

    @Test
    void calculateQuote_computesSplitFeesAccurately() {
        Space space = sampleFreeSpace(1L, 10L, 100.0);
        String start = LocalDate.now().plusDays(10).toString();
        String end = LocalDate.now().plusDays(13).toString(); // 4 days inclusive

        when(spaceRepository.findById(1L)).thenReturn(Optional.of(space));
        when(bookingRepository.existsOverlappingBooking(1L, start, end)).thenReturn(false);

        QuoteResponse quote = bookingService.calculateQuote(new QuoteRequest(1L, start, end));

        assertTrue(quote.available());
        assertEquals(4, quote.totalDays());
        assertEquals(400.00, quote.baseAmount(), 0.001);
        assertEquals(40.00, quote.creatorFee(), 0.001);
        assertEquals(20.00, quote.landlordFee(), 0.001);
        assertEquals(440.00, quote.totalChargedAmount(), 0.001);
        assertEquals(380.00, quote.landlordNetPayout(), 0.001);
    }

    @Test
    void calculateQuote_rejectsOverlappingDatesWithConflict() {
        Space space = sampleFreeSpace(1L, 10L, 100.0);
        String start = LocalDate.now().plusDays(5).toString();
        String end = LocalDate.now().plusDays(7).toString();

        when(spaceRepository.findById(1L)).thenReturn(Optional.of(space));
        when(bookingRepository.existsOverlappingBooking(1L, start, end)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> bookingService.calculateQuote(new QuoteRequest(1L, start, end)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("DATES_UNAVAILABLE", ex.getErrorCode());
    }

    @Test
    void calculateQuote_rejectsDurationAbove30Days() {
        Space space = sampleFreeSpace(1L, 10L, 100.0);
        String start = LocalDate.now().plusDays(5).toString();
        String end = LocalDate.now().plusDays(35).toString(); // 31 days

        when(spaceRepository.findById(1L)).thenReturn(Optional.of(space));

        ApiException ex = assertThrows(ApiException.class,
                () -> bookingService.calculateQuote(new QuoteRequest(1L, start, end)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("MAX_DURATION_EXCEEDED", ex.getErrorCode());
    }

    @Test
    void calculateQuote_rejectsPastDatesAndInvertedRange() {
        Space space = sampleFreeSpace(1L, 10L, 100.0);
        when(spaceRepository.findById(1L)).thenReturn(Optional.of(space));

        String pastStart = LocalDate.now().minusDays(1).toString();
        String futureEnd = LocalDate.now().plusDays(2).toString();
        ApiException pastEx = assertThrows(ApiException.class,
                () -> bookingService.calculateQuote(new QuoteRequest(1L, pastStart, futureEnd)));
        assertEquals("INVALID_DATES", pastEx.getErrorCode());

        String validStart = LocalDate.now().plusDays(5).toString();
        String earlierEnd = LocalDate.now().plusDays(3).toString();
        ApiException orderEx = assertThrows(ApiException.class,
                () -> bookingService.calculateQuote(new QuoteRequest(1L, validStart, earlierEnd)));
        assertEquals("INVALID_DATES", orderEx.getErrorCode());
    }

    @Test
    void createBooking_forbidsSelfBookingByLandlord() {
        Space space = sampleFreeSpace(1L, 10L, 100.0);
        String start = LocalDate.now().plusDays(5).toString();
        String end = LocalDate.now().plusDays(6).toString();

        when(spaceRepository.findById(1L)).thenReturn(Optional.of(space));

        ApiException ex = assertThrows(ApiException.class,
                () -> bookingService.createBooking(10L, new QuoteRequest(1L, start, end)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("SELF_BOOKING_NOT_ALLOWED", ex.getErrorCode());
    }

    @Test
    void acceptContract_enforcesOtpVerificationWhenOtpGenerated() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setSpaceId(1L);
        booking.setCreatorId(20L);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);

        Contract contract = new Contract();
        contract.setBookingId(50L);
        contract.setOtpCodeHash(passwordEncoder.encode("123456"));

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(bookingRepository.isBookingExpired(50L)).thenReturn(false);
        when(bookingRepository.findContractByBookingId(50L)).thenReturn(Optional.of(contract));

        ApiException wrongOtp = assertThrows(ApiException.class,
                () -> bookingService.acceptContract(50L, 20L, new ContractAcceptRequest(true, "999999"), "127.0.0.1"));
        assertEquals(HttpStatus.BAD_REQUEST, wrongOtp.getStatus());
        assertEquals("INVALID_OTP", wrongOtp.getErrorCode());
        verify(bookingRepository, never()).acceptContract(anyLong(), anyString());

        Booking acceptedBooking = new Booking();
        acceptedBooking.setId(50L);
        acceptedBooking.setSpaceId(1L);
        acceptedBooking.setCreatorId(20L);
        acceptedBooking.setStatus(BookingStatus.CONTRACT_ACCEPTED);
        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking), Optional.of(acceptedBooking));

        BookingResponse res = bookingService.acceptContract(50L, 20L, new ContractAcceptRequest(true, "123456"), "127.0.0.1");
        assertEquals(BookingStatus.CONTRACT_ACCEPTED, res.status());
        verify(bookingRepository).acceptContract(50L, "127.0.0.1");
    }

    @Test
    void cancelBooking_enforces48HourWindowAndRefundsPaidBookings() {
        Space space = sampleFreeSpace(1L, 10L, 100.0);
        when(spaceRepository.findById(1L)).thenReturn(Optional.of(space));

        // Less than 48h before startDate -> blocked
        Booking tooLate = new Booking();
        tooLate.setId(60L);
        tooLate.setSpaceId(1L);
        tooLate.setCreatorId(20L);
        tooLate.setStartDate(LocalDate.now().plusDays(1).toString());
        tooLate.setStatus(BookingStatus.PAID);
        when(bookingRepository.findById(60L)).thenReturn(Optional.of(tooLate));

        ApiException lateEx = assertThrows(ApiException.class,
                () -> bookingService.cancelBooking(60L, 20L, UserRole.CREATOR, "Change of plans"));
        assertEquals(HttpStatus.CONFLICT, lateEx.getStatus());
        assertEquals("CANCELLATION_WINDOW_EXPIRED", lateEx.getErrorCode());

        // More than 48h before startDate -> refunded and event deactivated
        Booking timely = new Booking();
        timely.setId(61L);
        timely.setSpaceId(1L);
        timely.setCreatorId(20L);
        timely.setStartDate(LocalDate.now().plusDays(5).toString());
        timely.setStatus(BookingStatus.PAID);
        timely.setStripePaymentIntentId("pi_test_123");

        Booking refunded = new Booking();
        refunded.setId(61L);
        refunded.setSpaceId(1L);
        refunded.setCreatorId(20L);
        refunded.setStartDate(timely.getStartDate());
        refunded.setStatus(BookingStatus.REFUNDED);

        when(bookingRepository.findById(61L)).thenReturn(Optional.of(timely), Optional.of(refunded));

        BookingResponse resp = bookingService.cancelBooking(61L, 20L, UserRole.CREATOR, "Valid cancellation");
        assertEquals(BookingStatus.REFUNDED, resp.status());
        verify(paymentService).refundPaymentIntent("pi_test_123");
        verify(bookingRepository).refundBooking(61L, "Valid cancellation");
        verify(eventRepository).deactivateByBookingId(61L);
    }
}