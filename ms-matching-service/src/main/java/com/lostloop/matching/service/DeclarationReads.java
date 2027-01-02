package com.lostloop.matching.service;

import com.lostloop.matching.client.DeclarationClient;
import com.lostloop.matching.dto.DeclarationDTO;

import io.github.resilience4j.retry.annotation.Retry;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeclarationReads {
    private final DeclarationClient client;

    public DeclarationReads(DeclarationClient client) {
        this.client = client;
    }

    @Retry(name = "remoteReads")
    public DeclarationDTO getDeclaration(Long id) {
        return client.getDeclaration(id);
    }

    @Retry(name = "remoteReads")
    public List<DeclarationDTO> getDeclarations(String type, String category) {
        return client.getDeclarations(type, category);
    }
}
