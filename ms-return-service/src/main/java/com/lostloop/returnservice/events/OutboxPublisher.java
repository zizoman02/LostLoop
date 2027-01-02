package com.lostloop.returnservice.events;

import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Component
@EnableScheduling
@ConditionalOnProperty(
        name = "lostloop.events.enabled",
        havingValue = "true",
        matchIfMissing = true)
public class OutboxPublisher {
    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafka;

    public OutboxPublisher(
            OutboxRepository repository,
            KafkaTemplate<String, String> kafka,
            MeterRegistry metrics) {
        this.repository = repository;
        this.kafka = kafka;
        metrics.gauge("lostloop.outbox.pending", repository, r -> r.countByPublishedFalse());
    }

    @Scheduled(fixedDelayString = "${lostloop.outbox.delay-ms:2000}")
    @Transactional
    public void publish() {
        for (var event : repository.findTop20ByPublishedFalseOrderByCreatedAtAsc()) {
            try {
                kafka.send("objets.restitues.v1", event.getId(), event.getPayload())
                        .get(5, TimeUnit.SECONDS);
                event.markPublished();
                repository.save(event);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception unavailable) {
                return;
            }
        }
    }
}
