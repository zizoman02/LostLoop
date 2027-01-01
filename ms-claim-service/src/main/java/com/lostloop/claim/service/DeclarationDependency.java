package com.lostloop.claim.service;

import com.lostloop.claim.client.DeclarationClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Service public class DeclarationDependency {
    private final DeclarationClient client;
    public DeclarationDependency(DeclarationClient client){this.client=client;}
    @CircuitBreaker(name="declarationService",fallbackMethod="fallback")
    public DeclarationClient.DeclarationView get(long id){return client.get(id);}
    public DeclarationClient.DeclarationView fallback(long id,Throwable error){
        if(error instanceof ResponseStatusException status)throw status;
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Declarations temporairement indisponibles");
    }
}
