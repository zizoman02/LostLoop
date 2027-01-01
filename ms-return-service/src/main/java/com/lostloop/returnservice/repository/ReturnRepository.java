
package com.lostloop.returnservice.repository;

import com.lostloop.returnservice.entity.Return;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface ReturnRepository extends JpaRepository<Return, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Return r where r.id=:id")
    Optional<Return> findForUpdate(Long id);

    List<Return> findByClaimId(Long claimId);

    Optional<Return> findByRequestKey(String requestKey);

    boolean existsByFoundIdAndStatus(Long foundId, String status);
}
