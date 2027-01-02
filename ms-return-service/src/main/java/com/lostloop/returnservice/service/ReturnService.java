package com.lostloop.returnservice.service;

import com.lostloop.returnservice.client.ClaimDTO;
import com.lostloop.returnservice.client.DeclarationDTO;
import com.lostloop.returnservice.entity.Return;
import com.lostloop.returnservice.events.OutboxEvent;
import com.lostloop.returnservice.events.OutboxRepository;
import com.lostloop.returnservice.repository.ReturnRepository;
import com.lostloop.returnservice.security.Actor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class ReturnService {
    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger(ReturnService.class);

    private final ReturnRepository returnRepository;
    private final ReturnDependencyService dependencyService;
    private final OutboxRepository outbox;
    private final ObjectMapper json;

    public ReturnService(
            ReturnRepository returnRepository,
            ReturnDependencyService dependencyService,
            OutboxRepository outbox,
            ObjectMapper json) {

        this.returnRepository = returnRepository;
        this.dependencyService = dependencyService;
        this.outbox = outbox;
        this.json = json;
    }

    // Create a return appointment
    @Transactional
    public Return createReturn(
            Long claimId, LocalDateTime slot, String pointAccueil, String requestKey) {

        // Validate input
        if (claimId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Claim ID is required");
        }

        if (slot == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Appointment date is required");
        }

        if (pointAccueil == null || pointAccueil.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Reception point is required");
        }

        if (requestKey == null || requestKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Idempotency-Key is required");
        }

        slot = slot.truncatedTo(ChronoUnit.MICROS);

        // Idempotency: return the existing result for the same request key
        var existingReturn = returnRepository.findByRequestKey(requestKey);

        if (existingReturn.isPresent()) {
            var old = existingReturn.get();
            if (!Objects.equals(old.getClaimId(), claimId)
                    || !Objects.equals(old.getSlot(), slot)
                    || !Objects.equals(old.getPointAccueil(), pointAccueil))
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Idempotency-Key deja utilisee avec un autre contenu");
            return old;
        }

        // Verify that the claim exists and has been accepted
        ClaimDTO claim = dependencyService.getClaim(claimId);

        if (claim == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found");
        }

        if (!"ACCEPTEE".equalsIgnoreCase(claim.getDecision())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The claim must be accepted before arranging a return");
        }

        // Get the found object ID from the claim
        Long foundId = claim.getFoundId();

        if (foundId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "The claim has no associated found declaration");
        }

        // Verify that the declaration exists and is a found object
        DeclarationDTO declaration = dependencyService.getDeclaration(foundId);

        if (declaration == null || !"TROUVE".equalsIgnoreCase(declaration.getType())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "The declaration must be a found object");
        }

        if (!"OUVERT".equals(declaration.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Objet deja restitue");

        // Prevent multiple active return appointments for the same object
        boolean alreadyScheduled = returnRepository.existsByFoundIdAndStatus(foundId, "PLANIFIE");

        if (alreadyScheduled) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A return appointment already exists for this object");
        }

        // Save the appointment
        Return newReturn = new Return(claimId, foundId, slot, pointAccueil, requestKey);

        newReturn.setLostId(claim.getLostId());
        newReturn.setDemandeurId(claim.getDemandeurId());
        newReturn.setActiveFoundId(foundId);
        return returnRepository.saveAndFlush(newReturn);
    }

    // Get a return by its ID
    public Return getReturnById(Long id) {

        var result =
                returnRepository
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Return not found"));
        Actor.owner(result.getDemandeurId());
        return result;
    }

    // Get all returns associated with a claim
    public List<Return> getReturnsByClaim(Long claimId) {

        var results =
                claimId != null
                        ? returnRepository.findByClaimId(claimId)
                        : Actor.manager()
                                ? returnRepository.findAll()
                                : returnRepository.findByDemandeurId(Actor.id());
        results.forEach(r -> Actor.owner(r.getDemandeurId()));
        return results;
    }

    // Complete the return after the object has been handed over
    @Transactional
    public Return completeReturn(Long id) {

        if (!Actor.manager())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Gestionnaire requis");
        Return existingReturn =
                returnRepository
                        .findForUpdate(id)
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Restitution introuvable"));

        // Idempotent: completing an already completed return changes nothing
        if ("TERMINE".equalsIgnoreCase(existingReturn.getStatus())) {
            return existingReturn;
        }

        existingReturn.setStatus("TERMINE");
        existingReturn.setDateRemise(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        existingReturn.setActiveFoundId(null);
        String eventId = UUID.randomUUID().toString();
        String payload =
                json.writeValueAsString(
                        Map.of(
                                "eventId",
                                eventId,
                                "returnId",
                                existingReturn.getId(),
                                "claimId",
                                existingReturn.getClaimId(),
                                "lostId",
                                existingReturn.getLostId(),
                                "foundId",
                                existingReturn.getFoundId(),
                                "dateRemise",
                                existingReturn.getDateRemise().toString()));
        outbox.save(new OutboxEvent(eventId, payload));

        LOG.info(
                "remise_confirmee returnId={} claimId={} foundId={}",
                existingReturn.getId(),
                existingReturn.getClaimId(),
                existingReturn.getFoundId());
        return returnRepository.save(existingReturn);
    }
}
