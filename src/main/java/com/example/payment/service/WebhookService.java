package com.example.payment.service;

import com.example.payment.entity.Payment;
import com.example.payment.entity.Status;
import com.example.payment.entity.WebhookEvent;
import com.example.payment.repository.PaymentRepo;
import com.example.payment.repository.WebhookEventRepo;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.ApiResource;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookService {

    private final PaymentRepo paymentRepo;
    private final PaymentService paymentService;
    private final WebhookEventRepo webhookEventRepository;

    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

    private static final Gson gson = new Gson();

    @Transactional
    public void handleWebhookEvent(String payload, String signatureHeader) throws SignatureVerificationException {
        log.info("Starting webhook event handling.");
        log.info("Received raw webhook payload: {}", payload);

        WebhookEvent webhookEvent = WebhookEvent.builder()
                .payload(payload)
                .receivedAt(LocalDateTime.now())
                .build();
        webhookEventRepository.save(webhookEvent);

        try {
            Event event = Webhook.constructEvent(payload, signatureHeader, webhookSecret);
            log.info("Webhook signature verified for event type: {}", event.getType());
            webhookEvent.setEventId(event.getId());
            webhookEventRepository.save(webhookEvent);
            log.info("Webhook event with ID {} persisted to database.", event.getId());
            processStripeEvent(event);
        } catch (SignatureVerificationException e) {
            log.error("Webhook signature verification failed. Event ID: {}", webhookEvent.getEventId(), e);
            throw e;
        } catch (Exception e) {
            log.error("Error processing Stripe webhook for event ID: {}", webhookEvent.getEventId(), e);
            throw e;
        }
    }

    private void processStripeEvent(Event event) {
        switch (event.getType()) {
            case "checkout.session.completed":
                log.info("Processing 'checkout.session.completed' event.");

                // New, more reliable deserialization logic
                try {
                    JsonObject eventObject = gson.fromJson(event.toJson(), JsonObject.class);
                    JsonObject dataObject = eventObject.getAsJsonObject("data").getAsJsonObject("object");
                    Session session = ApiResource.GSON.fromJson(dataObject.toString(), Session.class);

                    String medisyncPaymentId = session.getMetadata().get("medisyncPaymentId");

                    log.info("Extracted medisyncPaymentId from webhook metadata: {}", medisyncPaymentId);
                    Optional<Payment> optionalPayment = paymentService.getPaymentById(medisyncPaymentId);
                    if (optionalPayment.isPresent()) {
                        Payment payment = optionalPayment.get();
                        payment.setStatus(Status.SUCCESS);
                        payment.setSessionId(session.getId());
                        paymentService.updatePayment(payment);
                        log.info("Payment record successfully updated to COMPLETED for payment ID: {}", medisyncPaymentId);
                    } else {
                        log.error("Payment record not found for webhook event. Payment ID: {}", medisyncPaymentId);
                    }
                } catch (Exception e) {
                    log.error("Failed to process 'checkout.session.completed' event: {}", e.getMessage(), e);
                }
                break;
            case "checkout.session.async_payment_failed":
                log.warn("Processing 'checkout.session.async_payment_failed' event. Payment will be marked as FAILED.");
                StripeObject failedObject = event.getDataObjectDeserializer().getObject().orElse(null);
                if (failedObject != null) {
                    try {
                        Session session = ApiResource.GSON.fromJson(failedObject.toJson(), Session.class);
                        String medisyncPaymentId = session.getMetadata().get("medisyncPaymentId");
                        Optional<Payment> optionalPayment = paymentService.getPaymentById(medisyncPaymentId);
                        if (optionalPayment.isPresent()) {
                            Payment payment = optionalPayment.get();
                            payment.setStatus(Status.FAILED);
                            paymentService.updatePayment(payment);
                            log.info("Payment record successfully updated to FAILED for payment ID: {}", medisyncPaymentId);
                        } else {
                            log.error("Payment record not found for async payment failed event. Payment ID: {}", medisyncPaymentId);
                        }
                    } catch (Exception e) {
                        log.error("Failed to deserialize 'checkout.session.async_payment_failed' event object: {}", e.getMessage(), e);
                    }
                } else {
                    log.error("Event data object is not present in webhook payload.");
                }
                break;
            default:
                log.warn("Unhandled webhook event type: {}", event.getType());
                break;
        }
    }
}