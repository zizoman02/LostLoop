package com.lostloop.declaration.controller;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.lostloop.declaration.entity.Declaration;
import com.lostloop.declaration.repository.DeclarationRepository;
import com.lostloop.declaration.security.Actor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/declarations")
public class DeclarationController {
    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger(DeclarationController.class);
    private final DeclarationRepository repository;

    public DeclarationController(DeclarationRepository repository) {
        this.repository = repository;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Create(
            @Pattern(regexp = "PERDU|TROUVE") @NotNull String type,
            @NotBlank @Size(max = 100) String category,
            @NotBlank @Size(max = 2000) String description,
            @NotBlank @Size(max = 200) String location,
            @NotNull LocalDate date) {}

    public record Patch(
            @NotBlank @Size(max = 100) String category,
            @NotBlank @Size(max = 2000) String description,
            @NotBlank @Size(max = 200) String location,
            @NotNull LocalDate date,
            @NotNull Integer version) {}

    @PostMapping
    ResponseEntity<Declaration> create(@Valid @RequestBody Create input) {
        var d = new Declaration();
        d.setAuteurId(Actor.id());
        d.setType(input.type());
        d.setCategory(input.category().trim());
        d.setDescription(input.description());
        d.setLocation(input.location());
        d.setDate(input.date());
        d.setStatus("OUVERT");
        d = repository.saveAndFlush(d);
        LOG.info("declaration_created id={} type={}", d.getId(), d.getType());
        return ResponseEntity.created(URI.create("/declarations/" + d.getId())).body(d);
    }

    @GetMapping
    List<Declaration> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false, name = "categorie") String category) {
        return repository.findAll().stream()
                .filter(d -> type == null || type.equalsIgnoreCase(d.getType()))
                .filter(d -> category == null || category.equalsIgnoreCase(d.getCategory()))
                .toList();
    }

    @GetMapping("/instance")
    Map<String, String> instance() {
        return Map.of("instance", System.getenv().getOrDefault("HOSTNAME", "local"));
    }

    @GetMapping("/{id}")
    Declaration get(@PathVariable long id) {
        return repository
                .findById(id)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Declaration introuvable"));
    }

    @PatchMapping("/{id}")
    @Transactional
    Declaration patch(@PathVariable long id, @Valid @RequestBody Patch input) {
        var d = get(id);
        Actor.owner(d.getAuteurId());
        if (!"OUVERT".equals(d.getStatus()) || !Objects.equals(d.getVersion(), input.version()))
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Declaration cloturee ou version obsolete");
        d.setCategory(input.category());
        d.setDescription(input.description());
        d.setLocation(input.location());
        d.setDate(input.date());
        return repository.saveAndFlush(d);
    }
}
