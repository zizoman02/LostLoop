package com.lostloop.claim.service;

import com.lostloop.claim.client.DeclarationClient;

import io.github.resilience4j.retry.annotation.Retry;

import org.springframework.stereotype.Service;

/** Only remote GET requests may be retried. Business writes remain outside this bean. */
@Service
public class DeclarationReads {
    private final DeclarationClient client;

    public DeclarationReads(DeclarationClient client) {
        this.client = client;
    }

    @Retry(name = "remoteReads")
    public DeclarationClient.DeclarationView get(long id) {
        return client.get(id);
    }
}
