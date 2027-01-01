package com.lostloop.claim.repository;

import java.util.List;
import com.lostloop.claim.entity.Claim;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ClaimRepository extends JpaRepository<Claim,Long> { List<Claim> findByDemandeurId(long id); }
