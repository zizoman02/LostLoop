package com.lostloop.claim;

import static org.junit.jupiter.api.Assertions.*;

import com.lostloop.claim.entity.Claim;
import com.lostloop.claim.repository.ClaimRepository;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
class ClaimUniquenessTest {
    @Autowired ClaimRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    Claim accepted(long requester) {
        var c = new Claim();
        c.setLostId(1L);
        c.setFoundId(2L);
        c.setDemandeurId(requester);
        c.setProof("preuve privee");
        c.setDecision("ACCEPTEE");
        c.setAcceptedFoundId(2L);
        return c;
    }

    @Test
    void databaseRejectsTwoAcceptedClaimsForOneObject() {
        repository.saveAndFlush(accepted(101));
        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(accepted(102)));
        assertEquals(1, repository.count());
    }
}
