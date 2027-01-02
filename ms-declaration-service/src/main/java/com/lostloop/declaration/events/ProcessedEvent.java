package com.lostloop.declaration.events;

import jakarta.persistence.*;

@Entity
public class ProcessedEvent {
    @Id private String id;

    protected ProcessedEvent() {}

    public ProcessedEvent(String id) {
        this.id = id;
    }
}
