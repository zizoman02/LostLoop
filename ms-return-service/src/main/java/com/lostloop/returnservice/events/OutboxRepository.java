package com.lostloop.returnservice.events;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, String> {
    List<OutboxEvent> findTop20ByPublishedFalseOrderByCreatedAtAsc();

    long countByPublishedFalse();
}
