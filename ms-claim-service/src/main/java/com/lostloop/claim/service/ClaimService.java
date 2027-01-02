package com.lostloop.claim.service;

import com.lostloop.claim.entity.Claim;
import com.lostloop.claim.repository.ClaimRepository;
import com.lostloop.claim.security.Actor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClaimService {
    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger(ClaimService.class);
    private final ClaimRepository repository;
    private final DeclarationDependency declarations;

    public ClaimService(ClaimRepository repository, DeclarationDependency declarations) {
        this.repository = repository;
        this.declarations = declarations;
    }

    @Transactional
    public Claim create(long lost, long found, String proof) {
        if (lost == found || proof == null || proof.isBlank())
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "References et preuve obligatoires");
        var l = declarations.get(lost);
        var f = declarations.get(found);
        if (!"PERDU".equals(l.type()) || !"TROUVE".equals(f.type()))
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Types de declarations invalides");
        if (!"OUVERT".equals(l.status()) || !"OUVERT".equals(f.status()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Declaration cloturee");
        if (l.auteurId() != Actor.id())
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "La declaration perdue ne vous appartient pas");
        var c = new Claim();
        c.setLostId(lost);
        c.setFoundId(found);
        c.setDemandeurId(Actor.id());
        c.setProof(proof);
        c.setDecision("EN_ATTENTE");
        var saved = repository.saveAndFlush(c);
        LOG.info("claim_saved id={} decision={}", saved.getId(), saved.getDecision());
        return saved;
    }

    public Claim get(long id) {
        var c =
                repository
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Reclamation introuvable"));
        Actor.owner(c.getDemandeurId());
        return c;
    }

    public List<Claim> list(Long owner) {
        if (owner == null && Actor.manager()) return repository.findAll();
        long id = owner == null ? Actor.id() : owner;
        Actor.owner(id);
        return repository.findByDemandeurId(id);
    }

    @Transactional
    public Claim decide(long id, String decision, String motif) {
        if (!Actor.manager())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Gestionnaire requis");
        var c = get(id);
        if (!"EN_ATTENTE".equals(c.getDecision())) {
            if (c.getDecision().equals(decision) && c.getMotif().equals(motif)) return c;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Decision deja enregistree");
        }
        var l = declarations.get(c.getLostId());
        var f = declarations.get(c.getFoundId());
        if (!"OUVERT".equals(l.status()) || !"OUVERT".equals(f.status()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Objet deja restitue");
        c.setDecision(decision);
        c.setMotif(motif);
        c.setDateDecision(LocalDateTime.now());
        if ("ACCEPTEE".equals(decision)) c.setAcceptedFoundId(c.getFoundId());
        var saved = repository.saveAndFlush(c);
        LOG.info("claim_saved id={} decision={}", saved.getId(), saved.getDecision());
        return saved;
    }
}
