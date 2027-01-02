package com.lostloop.claim;

import static org.junit.jupiter.api.Assertions.*;

import com.lostloop.claim.service.DeclarationDependency;
import com.sun.net.httpserver.HttpServer;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@SpringBootTest(
        properties = {
            "resilience4j.retry.instances.remoteReads.maxAttempts=2",
            "resilience4j.retry.instances.remoteReads.waitDuration=1ms",
            "resilience4j.retry.instances.remoteReads.retryExceptions[0]=feign.FeignException",
            "resilience4j.retry.instances.remoteReads.ignoreExceptions[0]=org.springframework.web.server.ResponseStatusException"
        })
class DeclarationResilienceTest {
    static final AtomicInteger requests = new AtomicInteger();
    static volatile int status = 200;
    static volatile boolean recover;
    static final HttpServer server = startServer();

    static HttpServer startServer() {
        try {
            var result = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            result.createContext(
                    "/declarations",
                    exchange -> {
                        int count = requests.incrementAndGet();
                        int code = recover && count > 1 ? 200 : status;
                        byte[] payload =
                                (code == 200
                                                ? "{\"id\":1,\"auteurId\":101,\"type\":\"PERDU\",\"status\":\"OUVERT\",\"category\":\"Phone\",\"description\":\"Test\",\"location\":\"Accueil\",\"date\":\"2027-01-02\",\"version\":0}"
                                                : "{}")
                                        .getBytes(StandardCharsets.UTF_8);
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(code, payload.length);
                        try (var body = exchange.getResponseBody()) {
                            body.write(payload);
                        }
                    });
            result.start();
            return result;
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
    }

    @DynamicPropertySource
    static void endpoint(DynamicPropertyRegistry properties) {
        properties.add(
                "spring.cloud.openfeign.client.config.ms-declaration-service.url",
                () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @Autowired DeclarationDependency dependency;
    @Autowired CircuitBreakerRegistry circuits;

    @BeforeEach
    void reset() {
        requests.set(0);
        status = 200;
        recover = false;
        circuits.circuitBreaker("declarationService").reset();
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new JwtAuthenticationToken(
                                Jwt.withTokenValue("test-token")
                                        .header("alg", "RS256")
                                        .claim("uid", 101)
                                        .build(),
                                List.of(new SimpleGrantedAuthority("ROLE_ETUDIANT"))));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @Test
    void retriesATransientGetAndRecovers() {
        status = 503;
        recover = true;
        assertEquals(1L, dependency.get(1).id());
        assertEquals(2, requests.get());
    }

    @Test
    void neverRetriesAMissingReference() {
        status = 404;
        assertEquals(
                404,
                assertThrows(ResponseStatusException.class, () -> dependency.get(1))
                        .getStatusCode()
                        .value());
        assertEquals(1, requests.get());
    }

    @Test
    void outageIsBoundedAndReturns503() {
        status = 503;
        assertEquals(
                503,
                assertThrows(ResponseStatusException.class, () -> dependency.get(1))
                        .getStatusCode()
                        .value());
        assertEquals(2, requests.get());
    }

    @Test
    void openCircuitDoesNotContactTheRemoteService() {
        circuits.circuitBreaker("declarationService").transitionToOpenState();
        assertEquals(
                503,
                assertThrows(ResponseStatusException.class, () -> dependency.get(1))
                        .getStatusCode()
                        .value());
        assertEquals(0, requests.get());
    }
}
