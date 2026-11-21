package com.trentoviva.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trentoviva.backend.dto.BookingDtos.CreatePaymentIntentRequest;
import com.trentoviva.backend.dto.BookingDtos.PaymentIntentResponse;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.Booking;
import com.trentoviva.backend.model.BookingStatus;
import com.trentoviva.backend.repository.BookingRepository;
import com.trentoviva.backend.repository.EventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class PaymentService {

    private static final long WEBHOOK_TOLERANCE_SECONDS = 300L;

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final String stripeApiKey;
    private final String webhookSecret;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PaymentService(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            @Value("${stripe.api.key:sk_test_mock_trentoviva_local}") String stripeApiKey,
            @Value("${stripe.webhook.secret:}") String webhookSecret
    ) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.stripeApiKey = stripeApiKey;
        this.webhookSecret = webhookSecret;
    }

    @Transactional
    public PaymentIntentResponse createPaymentIntent(Long creatorId, CreatePaymentIntentRequest req) {
        Booking booking = bookingRepository.findById(req.bookingId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCreatorId().equals(creatorId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the booking creator can initiate payment");
        }

        if (booking.getStatus() != BookingStatus.CONTRACT_ACCEPTED) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "CONTRACT_NOT_ACCEPTED",
                    "Contract must be accepted before creating a payment intent"
            );
        }

        long amountCents = Math.round(booking.getTotalCreatorPaid() * 100.0);
        String currency = "eur";

        String paymentIntentId;
        String clientSecret;

        if (isRealStripeTestOrLiveKey(stripeApiKey)) {
            try {
                String form = "amount=" + amountCents
                        + "&currency=" + currency
                        + "&metadata[bookingId]=" + URLEncoder.encode(String.valueOf(booking.getId()), StandardCharsets.UTF_8);

                HttpClient client = HttpClient.newHttpClient();
                HttpRequest httpReq = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.stripe.com/v1/payment_intents"))
                        .header("Authorization", "Bearer " + stripeApiKey)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(form))
                        .build();

                HttpResponse<String> resp = client.send(httpReq, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    JsonNode json = objectMapper.readTree(resp.body());
                    paymentIntentId = json.path("id").asText();
                    clientSecret = json.path("client_secret").asText();
                } else {
                    JsonNode errJson = objectMapper.readTree(resp.body());
                    String stripeMsg = errJson.path("error").path("message").asText(resp.body());
                    throw new ApiException(HttpStatus.BAD_GATEWAY, "STRIPE_ERROR", "Stripe (" + resp.statusCode() + "): " + stripeMsg);
                }
            } catch (ApiException e) {
                throw e;
            } catch (Exception e) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "STRIPE_ERROR", "Error communicating with Stripe: " + e.getMessage());
            }
        } else {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 24);
            paymentIntentId = "pi_mock_" + suffix;
            clientSecret = paymentIntentId + "_secret_" + UUID.randomUUID().toString().substring(0, 8);
        }

        bookingRepository.setPaymentIntent(booking.getId(), paymentIntentId);
        bookingRepository.upsertPaymentRecord(booking.getId(), paymentIntentId, booking.getTotalCreatorPaid(), "PENDING");

        return new PaymentIntentResponse(clientSecret, paymentIntentId);
    }

    @Transactional
    public void handleWebhook(String rawPayload, String sigHeader) {
        if (rawPayload == null || rawPayload.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_PAYLOAD", "Webhook payload cannot be empty");
        }

        if (webhookSecret != null && !webhookSecret.isBlank()) {
            verifyStripeSignature(rawPayload, sigHeader, webhookSecret);
        }

        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            String eventType = root.path("type").asText("");
            JsonNode dataObj = root.path("data").path("object");

            if (!eventType.isBlank()) {
                switch (eventType) {
                    case "payment_intent.succeeded" -> {
                        String paymentIntentId = dataObj.path("id").asText(null);
                        String receiptUrl = dataObj.path("charges").path("data").path(0).path("receipt_url").asText(null);
                        markSucceeded(paymentIntentId, receiptUrl);
                    }
                    case "payment_intent.payment_failed" -> {
                        String paymentIntentId = dataObj.path("id").asText(null);
                        markFailed(paymentIntentId);
                    }
                    case "charge.refunded" -> {
                        String paymentIntentId = dataObj.path("payment_intent").asText(null);
                        markRefunded(paymentIntentId);
                    }
                    default -> {
                    }
                }
                return;
            }

            String paymentIntentId = root.path("paymentIntentId").asText(null);
            markSucceeded(paymentIntentId, null);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_PAYLOAD", "Malformed webhook JSON");
        }
    }

    private void markSucceeded(String paymentIntentId, String receiptUrl) {
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MISSING_PAYMENT_INTENT", "paymentIntentId not found in payload");
        }

        Booking booking = bookingRepository.findByStripePaymentIntentId(paymentIntentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "No booking found for paymentIntentId"));

        bookingRepository.upsertPaymentRecord(booking.getId(), paymentIntentId, booking.getTotalCreatorPaid(), "PENDING");
        bookingRepository.markPaymentSucceeded(paymentIntentId, receiptUrl);

        if (booking.getStatus() == BookingStatus.CONTRACT_ACCEPTED || booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
            bookingRepository.markAsPaid(booking.getId());
        }
    }

    private void markFailed(String paymentIntentId) {
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            return;
        }
        bookingRepository.findByStripePaymentIntentId(paymentIntentId).ifPresent(booking -> {
            bookingRepository.markPaymentStatusByIntent(paymentIntentId, "FAILED");
            if (booking.getStatus() == BookingStatus.CONTRACT_ACCEPTED || booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
                bookingRepository.cancelBooking(booking.getId(), "Stripe payment failed");
            }
        });
    }

    private void markRefunded(String paymentIntentId) {
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            return;
        }
        bookingRepository.findByStripePaymentIntentId(paymentIntentId).ifPresent(booking -> {
            bookingRepository.markPaymentStatusByIntent(paymentIntentId, "REFUNDED");
            if (booking.getStatus() == BookingStatus.PAID) {
                bookingRepository.refundBooking(booking.getId(), "Refunded via Stripe");
                eventRepository.deactivateByBookingId(booking.getId());
            }
        });
    }

    public void refundPaymentIntent(String paymentIntentId) {
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            return;
        }
        if (!isRealStripeTestOrLiveKey(stripeApiKey)) {
            bookingRepository.markPaymentStatusByIntent(paymentIntentId, "REFUNDED");
            return;
        }
        try {
            String form = "payment_intent=" + URLEncoder.encode(paymentIntentId, StandardCharsets.UTF_8);
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.stripe.com/v1/refunds"))
                    .header("Authorization", "Bearer " + stripeApiKey)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();

            HttpResponse<String> resp = client.send(httpReq, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                bookingRepository.markPaymentStatusByIntent(paymentIntentId, "REFUNDED");
            } else {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "STRIPE_REFUND_ERROR", "Stripe refund failed");
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "STRIPE_REFUND_ERROR", "Error communicating with Stripe for refund: " + e.getMessage());
        }
    }

    private void verifyStripeSignature(String payload, String sigHeader, String secret) {
        if (sigHeader == null || sigHeader.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MISSING_STRIPE_SIGNATURE", "Stripe-Signature header is required");
        }

        String timestamp = null;
        String expectedSig = null;
        for (String part : sigHeader.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2) {
                if ("t".equals(kv[0])) {
                    timestamp = kv[1];
                } else if ("v1".equals(kv[0])) {
                    expectedSig = kv[1];
                }
            }
        }

        if (timestamp == null || expectedSig == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STRIPE_SIGNATURE", "Invalid Stripe-Signature format");
        }

        long tsSeconds;
        try {
            tsSeconds = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STRIPE_SIGNATURE", "Invalid webhook timestamp");
        }

        long nowSeconds = Instant.now().getEpochSecond();
        if (Math.abs(nowSeconds - tsSeconds) > WEBHOOK_TOLERANCE_SECONDS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "WEBHOOK_TIMESTAMP_EXPIRED", "Webhook timestamp outside tolerance window");
        }

        try {
            String signedPayload = timestamp + "." + payload;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String computed = HexFormat.of().formatHex(mac.doFinal(signedPayload.getBytes(StandardCharsets.UTF_8)));

            if (!MessageDigest.isEqual(
                    computed.getBytes(StandardCharsets.UTF_8),
                    expectedSig.getBytes(StandardCharsets.UTF_8)
            )) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STRIPE_SIGNATURE", "Stripe webhook signature mismatch");
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SIGNATURE_VERIFICATION_ERROR", "Failed to verify webhook signature");
        }
    }

    private boolean isRealStripeTestOrLiveKey(String key) {
        return key != null && !key.isBlank() && !key.contains("mock");
    }
}
