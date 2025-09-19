package com.example.payment.service;

import com.example.payment.dto.PaymentRequest;
import com.example.payment.dto.PaymentResponse;
import com.example.payment.entity.Mode;
import com.example.payment.entity.Payment;
import com.example.payment.entity.Status;
import com.example.payment.repository.PaymentRepo;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.checkout.Session;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
public class PaymentService {

    private final PaymentRepo paymentRepo;
    private final String stripeApiKey;

    public PaymentService(@Value("${stripe.secretKey}") String stripeApiKey, PaymentRepo paymentRepo) {
        this.stripeApiKey = stripeApiKey;
        this.paymentRepo = paymentRepo;
        Stripe.apiKey = this.stripeApiKey;
        log.info("Stripe API key initialized.");
    }

    @Transactional
    public PaymentResponse checkoutProducts(PaymentRequest productRequest) {
        log.info("Creating Stripe Checkout Session for product: {}", productRequest.getName());

        final Payment payment = new Payment();
        payment.setAmount(productRequest.getAmount());
        payment.setCurrency(productRequest.getCurrency() != null ? productRequest.getCurrency() : "INR");
        payment.setName(productRequest.getName());
        payment.setMode(Mode.DEBIT_CARD);
        payment.setStatus(Status.PENDING);
        payment.setTransactionTimestamp(LocalDateTime.now());
        payment.setAppointmentId(productRequest.getAppointmentId());
        payment.setPatientId(productRequest.getPatientId());
        payment.setDoctorId(productRequest.getDoctorId());

        final Payment savedPayment = paymentRepo.save(payment);

        try {
            final SessionCreateParams.LineItem.PriceData.ProductData productData =
                    SessionCreateParams.LineItem.PriceData.ProductData.builder()
                            .setName(productRequest.getName())
                            .build();

            final SessionCreateParams.LineItem.PriceData priceData =
                    SessionCreateParams.LineItem.PriceData.builder()
                            .setCurrency(productRequest.getCurrency().toLowerCase())
                            .setUnitAmount(productRequest.getAmount().longValue() * 100)
                            .setProductData(productData)
                            .build();

            final SessionCreateParams.LineItem lineItem =
                    SessionCreateParams
                            .LineItem.builder()
                            .setPriceData(priceData)
                            .setQuantity(1L)
                            .build();

            final SessionCreateParams params =
                    SessionCreateParams.builder()
                            .setMode(SessionCreateParams.Mode.PAYMENT)
                            .setSuccessUrl(productRequest.getSuccessUrl() + "?session_id={CHECKOUT_SESSION_ID}&paymentId=" + savedPayment.getPId())
                            .setCancelUrl(productRequest.getCancelUrl())
                            .putMetadata("appointmentId", productRequest.getAppointmentId())
                            .putMetadata("patientId", productRequest.getPatientId())
                            .putMetadata("doctorId", productRequest.getDoctorId())
                            .putMetadata("medisyncPaymentId", savedPayment.getPId())
                            .addLineItem(lineItem)
                            .addExpand("payment_intent")
                            .build();

            final Session session = Session.create(params);

            savedPayment.setSessionId(session.getId());
            paymentRepo.save(savedPayment);

            log.info("Stripe Checkout Session created: {}", session.getId());

            return PaymentResponse.builder()
                    .status(Status.PENDING)
                    .message("Payment session created")
                    .sessionId(session.getId())
                    .sessionUrl(session.getUrl())
                    .build();

        } catch (StripeException e) {
            log.error("Error creating Stripe Checkout Session for product {}: {}", productRequest.getName(), e.getMessage(), e);
            savedPayment.setStatus(Status.FAILED);
            paymentRepo.save(savedPayment);

            return PaymentResponse.builder()
                    .status(Status.FAILED)
                    .message("Failed to create payment session: " + e.getMessage())
                    .build();
        }
    }

    public boolean verifyPayment(String sessionId, String paymentId) {
        Optional<Payment> paymentOptional = paymentRepo.findById(paymentId);
        if (paymentOptional.isPresent()) {
            Payment payment = paymentOptional.get();
            // Check if the payment status is SUCCESS and the session ID matches
            return payment.getStatus() == Status.SUCCESS && payment.getSessionId().equals(sessionId);
        }
        return false;
    }

    public Optional<Payment> getPaymentById(String paymentId) {
        return paymentRepo.findById(paymentId);
    }

    public Payment updatePayment(Payment payment) {
        return paymentRepo.save(payment);
    }
}