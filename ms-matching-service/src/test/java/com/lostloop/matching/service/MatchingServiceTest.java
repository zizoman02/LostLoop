package com.lostloop.matching.service;

import com.lostloop.matching.client.DeclarationClient;
import com.lostloop.matching.dto.DeclarationDTO;
import com.lostloop.matching.entity.Match;
import com.lostloop.matching.repository.MatchRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock
    private MatchRepository matchRepository;

    @Mock
    private DeclarationClient declarationClient;

    @InjectMocks
    private MatchingService matchingService;

    private DeclarationDTO lost;
    private DeclarationDTO found;

    @BeforeEach
    void setUp() {
        lost = new DeclarationDTO();
        lost.setId(1L);
        lost.setType("PERDU");
        lost.setCategory("Phone");
        lost.setLocation("Library");
        lost.setDate(LocalDate.of(2026, 12, 20));

        found = new DeclarationDTO();
        found.setId(2L);
        found.setType("TROUVE");
        found.setCategory("Phone");
        found.setLocation("Library");
        found.setDate(LocalDate.of(2026, 12, 22));
    }

    @Test
    void shouldReturn100WhenEverythingMatches() {

        when(declarationClient.getDeclaration(1L)).thenReturn(lost);
        when(declarationClient.getDeclarations("TROUVE", "Phone"))
                .thenReturn(List.of(found));

        when(matchRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<Match> results = matchingService.findMatches(1L);

        assertEquals(1, results.size());
        assertEquals(100.0, results.get(0).getScore());
        assertEquals("POTENTIAL", results.get(0).getStatus());
    }

    @Test
    void shouldReturn40WhenOnlyCategoryMatches() {

        found.setLocation("Cafeteria");
        found.setDate(LocalDate.of(2026, 12, 30));

        when(declarationClient.getDeclaration(1L)).thenReturn(lost);
        when(declarationClient.getDeclarations("TROUVE", "Phone"))
                .thenReturn(List.of(found));

        when(matchRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<Match> results = matchingService.findMatches(1L);

        assertEquals(1, results.size());
        assertEquals(40.0, results.get(0).getScore());
    }

    @Test
    void shouldRejectDeclarationThatIsNotLost() {

        lost.setType("TROUVE");

        when(declarationClient.getDeclaration(1L)).thenReturn(lost);

        assertThrows(
                IllegalArgumentException.class,
                () -> matchingService.findMatches(1L)
        );

        verify(declarationClient, never())
                .getDeclarations(anyString(), anyString());
    }

    @Test
    void shouldReturn70WhenDateIsMissing() {

        found.setDate(null);

        when(declarationClient.getDeclaration(1L)).thenReturn(lost);
        when(declarationClient.getDeclarations("TROUVE", "Phone"))
                .thenReturn(List.of(found));

        when(matchRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<Match> results = matchingService.findMatches(1L);

        assertEquals(70.0, results.get(0).getScore());
    }
}