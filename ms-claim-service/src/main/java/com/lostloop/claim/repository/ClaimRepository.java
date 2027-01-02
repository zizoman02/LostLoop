package com.lostloop.claim.repository;

import com.lostloop.claim.entity.Claim;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
    List<Claim> findByDemandeurId(long id);
}
