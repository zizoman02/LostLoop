package com.lostloop.declaration.events;

import com.lostloop.declaration.repository.DeclarationRepository;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "lostloop.events.enabled",
        havingValue = "true",
        matchIfMissing = true)
public class RestitutionConsumer {
    private final DeclarationRepository repository;
    private final ProcessedEventRepository processed;
    private final ObjectMapper json;

    public RestitutionConsumer(
            DeclarationRepository repository,
            ProcessedEventRepository processed,
            ObjectMapper json) {
        this.repository = repository;
        this.processed = processed;
        this.json = json;
    }

    @KafkaListener(topics = "objets.restitues.v1", groupId = "lostloop-declaration")
    @Transactional
    public void consume(String payload) {
        Map<?, ?> e = json.readValue(payload, Map.class);
        String id = UUID.fromString(e.get("eventId").toString()).toString();
        if (processed.existsById(id)) return;
        long lost = Long.parseLong(e.get("lostId").toString()),
                found = Long.parseLong(e.get("foundId").toString());
        repository.close(lost, found);
        processed.saveAndFlush(new ProcessedEvent(id));
    }
}
