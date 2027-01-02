package com.lostloop.returnservice;

import static org.junit.jupiter.api.Assertions.*;

import com.lostloop.returnservice.entity.Return;
import com.lostloop.returnservice.events.OutboxRepository;
import com.lostloop.returnservice.repository.ReturnRepository;
import com.lostloop.returnservice.service.ReturnService;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;

@SpringBootTest
class ReturnAtomicityTest {
    @Autowired ReturnRepository returns;
    @Autowired OutboxRepository events;
    @Autowired ReturnService service;

    @BeforeEach
    void clean() {
        events.deleteAll();
        returns.deleteAll();
        actor("GESTIONNAIRE");
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    static void actor(String role) {
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new JwtAuthenticationToken(
                                Jwt.withTokenValue("unit-test")
                                        .header("alg", "RS256")
                                        .claim("uid", 900)
                                        .build(),
                                List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    Return appointment(long claim, String key) {
        var r = new Return(claim, 2L, LocalDateTime.of(2027, 1, 2, 10, 0), "Accueil", key);
        r.setLostId(1L);
        r.setDemandeurId(101L);
        r.setActiveFoundId(2L);
        return returns.saveAndFlush(r);
    }

    @Test
    void repeatedConfirmationWritesOneEvent() {
        var r = appointment(1, "key-1");
        var first = service.completeReturn(r.getId());
        var second = service.completeReturn(r.getId());
        assertEquals("TERMINE", second.getStatus());
        assertEquals(first.getDateRemise(), second.getDateRemise());
        assertEquals(1, events.count());
    }

    @Test
    void studentCannotConfirmOrProduceEvent() {
        var r = appointment(1, "key-1");
        actor("ETUDIANT");
        assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () -> service.completeReturn(r.getId()))
                        .getStatusCode()
                        .value());
        assertEquals(0, events.count());
        assertEquals("PLANIFIE", returns.findById(r.getId()).orElseThrow().getStatus());
    }

    @Test
    void databaseRejectsConcurrentActiveAppointments() {
        appointment(1, "key-1");
        assertThrows(DataIntegrityViolationException.class, () -> appointment(2, "key-2"));
        assertEquals(1, returns.count());
    }

    @Test
    void simultaneousConfirmationsRemainIdempotent() throws Exception {
        var r = appointment(1, "key-1");
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        Callable<Return> task =
                () -> {
                    actor("GESTIONNAIRE");
                    try {
                        start.await();
                        return service.completeReturn(r.getId());
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                };
        try {
            var a = pool.submit(task);
            var b = pool.submit(task);
            start.countDown();
            assertEquals("TERMINE", a.get(10, TimeUnit.SECONDS).getStatus());
            assertEquals("TERMINE", b.get(10, TimeUnit.SECONDS).getStatus());
            assertEquals(1, events.count());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void appointmentListIsScopedForStudentsAndCompleteForManagers() {
        var own = appointment(1, "key-own");
        var other = new Return(2L, 3L, LocalDateTime.of(2027, 1, 2, 11, 0), "Accueil", "key-other");
        other.setLostId(4L);
        other.setDemandeurId(102L);
        other.setActiveFoundId(3L);
        returns.saveAndFlush(other);
        assertEquals(2, service.getReturnsByClaim(null).size());
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new JwtAuthenticationToken(
                                Jwt.withTokenValue("unit-test")
                                        .header("alg", "RS256")
                                        .claim("uid", 101)
                                        .build(),
                                List.of(new SimpleGrantedAuthority("ROLE_ETUDIANT"))));
        assertEquals(
                List.of(own.getId()),
                service.getReturnsByClaim(null).stream().map(Return::getId).toList());
        assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () -> service.getReturnsByClaim(2L))
                        .getStatusCode()
                        .value());
    }
}
