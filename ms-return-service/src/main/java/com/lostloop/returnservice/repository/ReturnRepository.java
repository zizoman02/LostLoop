
package com.lostloop.returnservice.repository;

import com.lostloop.returnservice.entity.Return;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReturnRepository extends JpaRepository<Return, Long> {

    List<Return> findByClaimId(Long claimId);

    Optional<Return> findByRequestKey(String requestKey);

    boolean existsByFoundIdAndStatus(Long foundId, String status);
}
