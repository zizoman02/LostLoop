package com.lostloop.matching.repository;

import com.lostloop.matching.entity.Match;

import org.springframework.data.jpa.repository.*;

import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByLostIdAndFoundId(Long lostId, Long foundId);

    List<Match> findByLostIdOrFoundId(Long lostId, Long foundId);

    @Modifying
    @Query("update Match m set m.status='CLOSED' where m.lostId=:lost or m.foundId=:found")
    int close(long lost, long found);

    List<Match> findByLostId(Long lostId);

    List<Match> findByFoundId(Long foundId);
}
