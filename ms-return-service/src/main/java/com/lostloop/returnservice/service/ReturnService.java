package com.lostloop.returnservice.service;

import com.lostloop.returnservice.client.ClaimDTO;
import com.lostloop.returnservice.client.DeclarationDTO;
import com.lostloop.returnservice.entity.Return;
import com.lostloop.returnservice.repository.ReturnRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReturnService {

    private final ReturnRepository returnRepository;
    private final ReturnDependencyService dependencyService;

    public ReturnService(
            ReturnRepository returnRepository,
            ReturnDependencyService dependencyService) {

        this.returnRepository = returnRepository;
        this.dependencyService = dependencyService;
    }

    // Create a return appointment
    @Transactional
    public Return createReturn(
            Long claimId,
            LocalDateTime slot,
            String pointAccueil,
            String requestKey) {

        // Validate input
        if (claimId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Claim ID is required");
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

        // Idempotency: return the existing result for the same request key
        var existingReturn = returnRepository.findByRequestKey(requestKey);

        if (existingReturn.isPresent()) {
            return existingReturn.get();
        }

        // Verify that the claim exists and has been accepted
        ClaimDTO claim = dependencyService.getClaim(claimId);

        if (claim == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Claim not found");
        }

        if (!"ACCEPTEE".equalsIgnoreCase(claim.getDecision())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The claim must be accepted before arranging a return");
        }

        // Get the found object ID from the claim
        Long foundId = claim.getFoundId();

        if (foundId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The claim has no associated found declaration");
        }

        // Verify that the declaration exists and is a found object
        DeclarationDTO declaration =
                dependencyService.getDeclaration(foundId);

        if (declaration == null ||
                !"TROUVE".equalsIgnoreCase(declaration.getType())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The declaration must be a found object");
        }

        // Prevent multiple active return appointments for the same object
        boolean alreadyScheduled =
                returnRepository.existsByFoundIdAndStatus(foundId, "PLANIFIE");

        if (alreadyScheduled) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A return appointment already exists for this object");
        }

        // Save the appointment
        Return newReturn = new Return(
                claimId,
                foundId,
                slot,
                pointAccueil,
                requestKey
        );

        return returnRepository.save(newReturn);
    }

    // Get a return by its ID
    public Return getReturnById(Long id) {

        return returnRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Return not found"));
    }

    // Get all returns associated with a claim
    public List<Return> getReturnsByClaim(Long claimId) {

        return returnRepository.findByClaimId(claimId);
    }

    // Complete the return after the object has been handed over
    @Transactional
    public Return completeReturn(Long id) {

        Return existingReturn = getReturnById(id);

        // Idempotent: completing an already completed return changes nothing
        if ("TERMINE".equalsIgnoreCase(existingReturn.getStatus())) {
            return existingReturn;
        }

        existingReturn.setStatus("TERMINE");
        existingReturn.setDateRemise(LocalDateTime.now());

        return returnRepository.save(existingReturn);
    }
}