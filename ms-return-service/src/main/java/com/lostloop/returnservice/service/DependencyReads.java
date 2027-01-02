package com.lostloop.returnservice.service;

import com.lostloop.returnservice.client.*;

import io.github.resilience4j.retry.annotation.Retry;

import org.springframework.stereotype.Service;

@Service
public class DependencyReads {
    private final ClaimClient claims;
    private final DeclarationClient declarations;

    public DependencyReads(ClaimClient claims, DeclarationClient declarations) {
        this.claims = claims;
        this.declarations = declarations;
    }

    @Retry(name = "remoteReads")
    public ClaimDTO getClaim(Long id) {
        return claims.getClaim(id);
    }

    @Retry(name = "remoteReads")
    public DeclarationDTO getDeclaration(Long id) {
        return declarations.getDeclaration(id);
    }
}
