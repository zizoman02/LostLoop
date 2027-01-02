package com.lostloop.returnservice;

import static org.junit.jupiter.api.Assertions.*;

import com.lostloop.returnservice.client.ClaimDTO;
import com.lostloop.returnservice.client.DeclarationDTO;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

class RemoteContractsTest {
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void claimCanBeReadWithoutCopyingItsPrivateProofIntoTheReturnModel() {
        String response =
                """
                {"id":7,"lostId":1,"foundId":2,"demandeurId":101,"decision":"ACCEPTEE",
                 "proof":"preuve confidentielle fictive","motif":"verifiee",
                 "dateDecision":"2027-01-02T10:00:00","acceptedFoundId":2,"version":1}
                """;
        ClaimDTO claim = json.readValue(response, ClaimDTO.class);
        assertEquals(1L, claim.getLostId());
        assertEquals(2L, claim.getFoundId());
        assertEquals(101L, claim.getDemandeurId());
        assertEquals("ACCEPTEE", claim.getDecision());
        assertFalse(json.writeValueAsString(claim).contains("confidentielle"));
        assertFalse(json.writeValueAsString(claim).contains("proof"));
    }

    @Test
    void completeDeclarationResponseIsCompatibleWithTheMinimalFeignView() {
        String response =
                """
                {"id":2,"auteurId":102,"type":"TROUVE","category":"Phone","description":"Objet test",
                 "location":"Accueil","date":"2027-01-02","status":"OUVERT","version":0}
                """;
        DeclarationDTO declaration = json.readValue(response, DeclarationDTO.class);
        assertEquals(2L, declaration.getId());
        assertEquals("TROUVE", declaration.getType());
        assertEquals("OUVERT", declaration.getStatus());
    }
}
