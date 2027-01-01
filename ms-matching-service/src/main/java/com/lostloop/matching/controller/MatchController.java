package com.lostloop.matching.controller;

import com.lostloop.matching.entity.Match;
import com.lostloop.matching.service.MatchingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/matches")
public class MatchController {

    private final MatchingService matchingService;

    public MatchController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    // Generate matches for a lost declaration
    @PostMapping
    public List<Match> findMatches(@RequestParam Long lostId) {
        return matchingService.findMatches(lostId);
    }

    // Get matches for a declaration
    @GetMapping
    public List<Match> getMatches(
            @RequestParam Long declarationId) {
        return matchingService.getMatchesByDeclaration(declarationId);
    }

    // Get one match by ID
    @GetMapping("/{id}")
    public Match getMatch(@PathVariable Long id) {
        return matchingService.getMatchById(id);
    }
}