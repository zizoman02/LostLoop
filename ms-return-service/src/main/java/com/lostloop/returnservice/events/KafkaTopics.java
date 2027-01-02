package com.lostloop.returnservice.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(
        name = "lostloop.events.enabled",
        havingValue = "true",
        matchIfMissing = true)
public class KafkaTopics {
    @Bean
    NewTopic restitutions() {
        return TopicBuilder.name("objets.restitues.v1").partitions(3).replicas(1).build();
    }
}
