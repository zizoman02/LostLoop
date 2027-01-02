package com.lostloop.claim.service;

import com.lostloop.claim.client.DeclarationClient;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DeclarationDependency {
    private final DeclarationReads reads;

    public DeclarationDependency(DeclarationReads reads) {
        this.reads = reads;
    }

    @CircuitBreaker(name = "declarationService", fallbackMethod = "fallback")
    public DeclarationClient.DeclarationView get(long id) {
        return reads.get(id);
    }

    public DeclarationClient.DeclarationView fallback(long id, Throwable error) {
        if (error instanceof ResponseStatusException status) throw status;
        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Declarations temporairement indisponibles");
    }
}
