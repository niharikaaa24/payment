package com.example.payment.repository;

import com.example.payment.entity.WebhookEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WebhookEventRepo extends MongoRepository<WebhookEvent, String> {

    boolean existsByEventId(String eventId);
}