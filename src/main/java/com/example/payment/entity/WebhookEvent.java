package com.example.payment.entity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "webhook_events")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebhookEvent {

    @Id
    private String id;

    @Indexed(unique = true)
    @NotBlank(message = "Event ID is required")
    private String eventId;

    @NotBlank(message = "Payload cannot be empty")
    private String payload;

    @NotNull(message = "ReceivedAt timestamp is required")
    @PastOrPresent(message = "ReceivedAt cannot be in the future")
    private LocalDateTime receivedAt;
}