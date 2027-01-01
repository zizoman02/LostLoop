package com.lostloop.returnservice.service;

import com.lostloop.returnservice.client.ClaimClient;
import com.lostloop.returnservice.client.ClaimDTO;
import com.lostloop.returnservice.client.DeclarationClient;
import com.lostloop.returnservice.client.DeclarationDTO;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReturnDependencyService {

    private final ClaimClient claimClient;
    private final DeclarationClient declarationClient;

    public ReturnDependencyService(
            ClaimClient claimClient,
            DeclarationClient declarationClient) {
        this.claimClient = claimClient;
        this.declarationClient = declarationClient;
    }

    @CircuitBreaker(name = "claimService", fallbackMethod = "claimFallback")
    public ClaimDTO getClaim(Long id) {
        return claimClient.getClaim(id);
    }

    public ClaimDTO claimFallback(Long id, Throwable ex) {
        if (ex instanceof ResponseStatusException status) throw status;
        if (ex instanceof IllegalArgumentException bad) throw bad;
        if (ex instanceof FeignException.NotFound) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Claim not found");
        }
        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Claim service unavailable");
    }

    @CircuitBreaker(name = "declarationService",
            fallbackMethod = "declarationFallback")
    public DeclarationDTO getDeclaration(Long id) {
        return declarationClient.getDeclaration(id);
    }

    public DeclarationDTO declarationFallback(Long id, Throwable ex) {
        if (ex instanceof ResponseStatusException status) throw status;
        if (ex instanceof IllegalArgumentException bad) throw bad;
        if (ex instanceof FeignException.NotFound) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Declaration not found");
        }
        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Declaration service unavailable");
    }
}