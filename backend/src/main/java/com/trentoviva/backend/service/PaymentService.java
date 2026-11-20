package com.trentoviva.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trentoviva.backend.dto.BookingDtos.CreatePaymentIntentRequest;
import com.trentoviva.backend.dto.BookingDtos.PaymentIntentResponse;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.Booking;
import com.trentoviva.backend.model.BookingStatus;
import com.trentoviva.backend.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class PaymentService {

    private final BookingRepository bookingRepository;
    private final String stripeApiKey;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PaymentService(
            BookingRepository bookingRepository,
            @Value("${stripe.api.key:sk_test_mock_trentoviva_local}") String stripeApiKey
    ) {
        this.bookingRepository = bookingRepository;
        this.stripeApiKey = stripeApiKey;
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
                    throw new ApiException(HttpStatus.BAD_GATEWAY, "STRIPE_ERROR", "Stripe PaymentIntent creation failed");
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

        return new PaymentIntentResponse(clientSecret, paymentIntentId);
    }

    @Transactional
    public void handleWebhook(String rawPayload) {
        if (rawPayload == null || rawPayload.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_PAYLOAD", "Webhook payload cannot be empty");
        }

        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            String eventType = root.path("type").asText("");
            String paymentIntentId = null;

            if (!eventType.isBlank()) {
                if (!"payment_intent.succeeded".equals(eventType)) {
                    return;
                }
                paymentIntentId = root.path("data").path("object").path("id").asText(null);
            } else {
                paymentIntentId = root.path("paymentIntentId").asText(null);
            }

            if (paymentIntentId == null || paymentIntentId.isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "MISSING_PAYMENT_INTENT", "paymentIntentId not found in payload");
            }

            Booking booking = bookingRepository.findByStripePaymentIntentId(paymentIntentId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "No booking found for paymentIntentId"));

            if (booking.getStatus() == BookingStatus.CONTRACT_ACCEPTED || booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
                bookingRepository.markAsPaid(booking.getId());
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_PAYLOAD", "Malformed webhook JSON");
        }
    }

    public void refundPaymentIntent(String paymentIntentId) {
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            return;
        }
        if (!isRealStripeTestOrLiveKey(stripeApiKey)) {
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
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "STRIPE_REFUND_ERROR", "Stripe refund failed");
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "STRIPE_REFUND_ERROR", "Error communicating with Stripe for refund: " + e.getMessage());
        }
    }

    private boolean isRealStripeTestOrLiveKey(String key) {
        return key != null && !key.isBlank() && !key.contains("mock");
    }
}
