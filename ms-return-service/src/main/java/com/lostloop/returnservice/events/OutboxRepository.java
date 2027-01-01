package com.lostloop.returnservice.events;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OutboxRepository extends JpaRepository<OutboxEvent,String> {
    List<OutboxEvent> findTop20ByPublishedFalseOrderByCreatedAtAsc();
    long countByPublishedFalse();
}
