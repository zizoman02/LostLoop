package com.lostloop.returnservice.events;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class OutboxEvent {
    @Id private String id;

    @Column(nullable = false, length = 8000)
    private String payload;

    private Instant createdAt;
    private boolean published;

    protected OutboxEvent() {}

    public OutboxEvent(String id, String payload) {
        this.id = id;
        this.payload = payload;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getPayload() {
        return payload;
    }

    public boolean isPublished() {
        return published;
    }

    public void markPublished() {
        published = true;
    }
}
