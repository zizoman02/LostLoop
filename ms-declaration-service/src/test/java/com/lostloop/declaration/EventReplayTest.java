package com.lostloop.declaration;

import static org.junit.jupiter.api.Assertions.*;

import com.lostloop.declaration.entity.Declaration;
import com.lostloop.declaration.events.ProcessedEventRepository;
import com.lostloop.declaration.events.RestitutionConsumer;
import com.lostloop.declaration.repository.DeclarationRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@SpringBootTest(properties = "lostloop.events.enabled=true")
class EventReplayTest {
    @Autowired DeclarationRepository declarations;
    @Autowired ProcessedEventRepository processed;
    @Autowired RestitutionConsumer consumer;
    @Autowired ObjectMapper json;

    @Test
    void replayClosesBothObjectsOnlyOnce() {
        processed.deleteAll();
        declarations.deleteAll();
        var lost = declaration("PERDU");
        var found = declaration("TROUVE");
        String event =
                json.writeValueAsString(
                        Map.of(
                                "eventId",
                                UUID.randomUUID().toString(),
                                "lostId",
                                lost.getId(),
                                "foundId",
                                found.getId()));
        consumer.consume(event);
        Integer firstVersion = declarations.findById(found.getId()).orElseThrow().getVersion();
        consumer.consume(event);
        assertEquals("CLOTURE", declarations.findById(lost.getId()).orElseThrow().getStatus());
        assertEquals("CLOTURE", declarations.findById(found.getId()).orElseThrow().getStatus());
        assertEquals(firstVersion, declarations.findById(found.getId()).orElseThrow().getVersion());
        assertEquals(1, processed.count());
    }

    Declaration declaration(String type) {
        var d = new Declaration();
        d.setAuteurId(101L);
        d.setType(type);
        d.setCategory("Telephone");
        d.setDescription("Exemple test");
        d.setLocation("Accueil");
        d.setDate(LocalDate.of(2027, 1, 1));
        d.setStatus("OUVERT");
        return declarations.saveAndFlush(d);
    }
}
