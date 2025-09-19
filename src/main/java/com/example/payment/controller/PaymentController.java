package com.example.payment.controller;

import com.example.payment.dto.PaymentRequest;
import com.example.payment.dto.PaymentResponse;
import com.example.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;

    @Autowired
    public PaymentController(PaymentService paymentService) {

        this.paymentService = paymentService;
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verifyPayment(
            @RequestParam String sessionId,
            @RequestParam String paymentId) {

        log.info("Received verification request for payment ID: {}", paymentId);
        boolean isVerified = paymentService.verifyPayment(sessionId, paymentId);

        if (isVerified) {
            log.info("Payment verified successfully for ID: {}", paymentId);
            return ResponseEntity.ok(Collections.singletonMap("message", "Payment verified."));
        } else {
            log.error("Payment verification failed for ID: {}", paymentId);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Collections.singletonMap("message", "Payment verification failed."));
        }
    }


    @PostMapping("/checkout")
    public ResponseEntity<PaymentResponse> checkoutProducts(@Valid @RequestBody PaymentRequest request) {
        log.info("Received payment initiation request for appointment: {}");
        PaymentResponse stripeResponse = paymentService.checkoutProducts(request);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(stripeResponse);
    }



}