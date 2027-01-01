package com.lostloop.matching.repository;

import com.lostloop.matching.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findByLostId(Long lostId);

    List<Match> findByFoundId(Long foundId);
}