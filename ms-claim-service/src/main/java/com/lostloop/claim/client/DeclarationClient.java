package com.lostloop.claim.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "ms-declaration-service")
public interface DeclarationClient {
    @JsonIgnoreProperties(ignoreUnknown = true)
    record DeclarationView(Long id, Long auteurId, String type, String status) {}

    @GetMapping("/declarations/{id}")
    DeclarationView get(@PathVariable("id") long id);
}
