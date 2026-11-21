package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.BookingDtos.CreatePaymentIntentRequest;
import com.trentoviva.backend.dto.BookingDtos.PaymentIntentResponse;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.Booking;
import com.trentoviva.backend.model.BookingStatus;
import com.trentoviva.backend.repository.BookingRepository;
import com.trentoviva.backend.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String TEST_SECRET = "whsec_unit_test_secret";

    @Mock private BookingRepository bookingRepository;
    @Mock private EventRepository eventRepository;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(
                bookingRepository,
                eventRepository,
                "sk_test_mock_trentoviva",
                TEST_SECRET
        );
    }

    @Test
    void createPaymentIntent_requiresContractAccepted() {
        Booking pending = new Booking();
        pending.setId(10L);
        pending.setCreatorId(5L);
        pending.setStatus(BookingStatus.PENDING_PAYMENT);

        when(bookingRepository.findById(10L)).thenReturn(Optional.of(pending));

        ApiException ex = assertThrows(ApiException.class,
                () -> paymentService.createPaymentIntent(5L, new CreatePaymentIntentRequest(10L)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("CONTRACT_NOT_ACCEPTED", ex.getErrorCode());
    }

    @Test
    void createPaymentIntent_generatesMockIntentWhenContractAccepted() {
        Booking accepted = new Booking();
        accepted.setId(10L);
        accepted.setCreatorId(5L);
        accepted.setTotalCreatorPaid(220.0);
        accepted.setStatus(BookingStatus.CONTRACT_ACCEPTED);

        when(bookingRepository.findById(10L)).thenReturn(Optional.of(accepted));

        PaymentIntentResponse res = paymentService.createPaymentIntent(5L, new CreatePaymentIntentRequest(10L));
        assertNotNull(res.paymentIntentId());
        assertTrue(res.paymentIntentId().startsWith("pi_mock_"));
        assertTrue(res.clientSecret().contains(res.paymentIntentId()));
        verify(bookingRepository).setPaymentIntent(10L, res.paymentIntentId());
    }

    @Test
    void handleWebhook_verifiesHmacSignatureAndMarksBookingPaid() throws Exception {
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setTotalCreatorPaid(220.0);
        booking.setStatus(BookingStatus.CONTRACT_ACCEPTED);

        when(bookingRepository.findByStripePaymentIntentId("pi_mock_999")).thenReturn(Optional.of(booking));

        String payload = "{\"type\":\"payment_intent.succeeded\",\"data\":{\"object\":{\"id\":\"pi_mock_999\"}}}";
        String sigHeader = signPayload(payload, TEST_SECRET);

        paymentService.handleWebhook(payload, sigHeader);

        verify(bookingRepository).markPaymentSucceeded("pi_mock_999", null);
        verify(bookingRepository).markAsPaid(10L);
    }

    @Test
    void handleWebhook_rejectsTamperedSignature() {
        String payload = "{\"type\":\"payment_intent.succeeded\",\"data\":{\"object\":{\"id\":\"pi_mock_999\"}}}";
        String badSig = "t=" + Instant.now().getEpochSecond() + ",v1=deadbeef";

        ApiException ex = assertThrows(ApiException.class,
                () -> paymentService.handleWebhook(payload, badSig));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("INVALID_STRIPE_SIGNATURE", ex.getErrorCode());
        verify(bookingRepository, never()).markAsPaid(anyLong());
    }

    @Test
    void handleWebhook_deactivatesEventOnChargeRefunded() throws Exception {
        Booking paid = new Booking();
        paid.setId(10L);
        paid.setStatus(BookingStatus.PAID);

        when(bookingRepository.findByStripePaymentIntentId("pi_mock_999")).thenReturn(Optional.of(paid));

        String payload = "{\"type\":\"charge.refunded\",\"data\":{\"object\":{\"payment_intent\":\"pi_mock_999\"}}}";
        String sigHeader = signPayload(payload, TEST_SECRET);

        paymentService.handleWebhook(payload, sigHeader);

        verify(bookingRepository).refundBooking(10L, "Refunded via Stripe");
        verify(eventRepository).deactivateByBookingId(10L);
    }

    private String signPayload(String payload, String secret) throws Exception {
        long ts = Instant.now().getEpochSecond();
        String signed = ts + "." + payload;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String v1 = HexFormat.of().formatHex(mac.doFinal(signed.getBytes(StandardCharsets.UTF_8)));
        return "t=" + ts + ",v1=" + v1;
    }
}