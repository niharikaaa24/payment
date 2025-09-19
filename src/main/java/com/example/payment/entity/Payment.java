package com.example.payment.entity; // Corrected package name

import com.example.payment.entity.Mode;
import com.example.payment.entity.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.io.Serializable;

@Document(collection = "payments")
@Data
public class Payment implements Serializable {

    @Id
    private String pId;

    @NotBlank(message = "Product name is required") // Added name
    private String name;

    @NotNull(message = "Amount is required")
    private BigDecimal amount;

    @NotBlank(message = "Currency is required") // Added currency
    private String currency;

    @NotBlank(message = "Appointment ID is required") // Keep if linking to medisync
    private String appointmentId;

    @NotBlank(message = "Patient ID is required") // Keep if linking to medisync
    private String patientId;

    @NotBlank(message = "Doctor ID is required") // Keep if linking to medisync
    private String doctorId;

    @NotNull(message = "Payment mode is required")
    private Mode mode; // Enum for payment method type

    @NotNull(message = "Transaction status is required")
    private Status status; // Enum for transaction status

    private LocalDateTime transactionTimestamp;
    private String sessionId;

    private String paymentGatewaySessionId;
    private String paymentGatewayTransactionId;
    private String paymentGatewaySessionUrl;
    private String paymentGatewayRawResponse;
}