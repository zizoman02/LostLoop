package com.lostloop.claim.controller;

import com.lostloop.claim.entity.Claim;
import com.lostloop.claim.service.ClaimService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/claims")
public class ClaimController {
    private final ClaimService service;

    public ClaimController(ClaimService service) {
        this.service = service;
    }

    public record Create(
            @NotNull @Positive Long lostId,
            @NotNull @Positive Long foundId,
            @NotBlank @Size(max = 5000) String proof) {}

    public record Decision(
            @NotNull @Pattern(regexp = "ACCEPTEE|REFUSEE") String decision,
            @NotBlank @Size(max = 1000) String motif) {}

    @PostMapping
    ResponseEntity<Claim> create(@Valid @RequestBody Create b) {
        var c = service.create(b.lostId(), b.foundId(), b.proof());
        return ResponseEntity.created(URI.create("/claims/" + c.getId())).body(c);
    }

    @GetMapping("/{id}")
    Claim get(@PathVariable long id) {
        return service.get(id);
    }

    @GetMapping
    List<Claim> list(@RequestParam(required = false) Long demandeurId) {
        return service.list(demandeurId);
    }

    @PatchMapping("/{id}/decision")
    Claim decide(@PathVariable long id, @Valid @RequestBody Decision b) {
        return service.decide(id, b.decision(), b.motif());
    }
}
