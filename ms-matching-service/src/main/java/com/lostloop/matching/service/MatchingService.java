package com.lostloop.matching.service;

import com.lostloop.matching.client.DeclarationClient;
import com.lostloop.matching.dto.DeclarationDTO;
import com.lostloop.matching.entity.Match;
import com.lostloop.matching.repository.MatchRepository;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class MatchingService {

    private final MatchRepository matchRepository;
    private final DeclarationClient declarationClient;

    public MatchingService(
            MatchRepository matchRepository,
            DeclarationClient declarationClient) {

        this.matchRepository = matchRepository;
        this.declarationClient = declarationClient;
    }

    @CircuitBreaker(
            name = "declarationService",
            fallbackMethod = "declarationFallback"
    )
    public List<Match> findMatches(Long lostId) {

        DeclarationDTO lost =
                declarationClient.getDeclaration(lostId);

        if (!"PERDU".equalsIgnoreCase(lost.getType())) {
            throw new IllegalArgumentException(
                    "Declaration must be of type PERDU"
            );
        }

        List<DeclarationDTO> foundDeclarations =
                declarationClient.getDeclarations(
                        "TROUVE",
                        lost.getCategory()
                );

        List<Match> results = new ArrayList<>();


        for (DeclarationDTO found : foundDeclarations) {

            if (found.getId().equals(lost.getId())) {
                continue;
            }

            double score = 0;
            List<String> motifs = new ArrayList<>();

            if (same(lost.getCategory(), found.getCategory())) {
                score += 40;
                motifs.add("Same category");
            }

            if (same(lost.getLocation(), found.getLocation())) {
                score += 30;
                motifs.add("Same location");
            }

            if (lost.getDate() != null && found.getDate() != null) {

                long days = Math.abs(
                        ChronoUnit.DAYS.between(
                                lost.getDate(),
                                found.getDate()
                        )
                );

                if (days <= 7) {
                    score += 30;
                    motifs.add("Dates within 7 days");
                }
            }


            if (score > 0) {

                results.add(new Match(
                        lost.getId(),
                        found.getId(),
                        score,
                        motifs,
                        "POTENTIAL"
                ));
            }
        }

        return matchRepository.saveAll(results);
    }

    private boolean same(String first, String second) {

        return first != null
                && second != null
                && first.trim().equalsIgnoreCase(second.trim());
    }

    public List<Match> getMatchesByDeclaration(Long declarationId) {

        return matchRepository.findByLostId(declarationId);
    }

    public Match getMatchById(Long id) {

        return matchRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Match not found: " + id)
                );
    }

    public List<Match> declarationFallback(
            Long lostId,
            Throwable ex) {

        if (ex instanceof FeignException.NotFound) {
            throw (FeignException.NotFound) ex;
        }

        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Declaration Service is unavailable"
        );
    }
}
