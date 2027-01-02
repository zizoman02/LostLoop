package com.lostloop.matching.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "matches",
        uniqueConstraints = @UniqueConstraint(columnNames = {"lost_id", "found_id"}))
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long lostId;
    private Long foundId;

    private double score;

    @ElementCollection(fetch = FetchType.EAGER)
    private List<String> motifs = new ArrayList<>();

    private String status = "POTENTIAL";

    public Match() {}

    public Match(Long lostId, Long foundId, double score, List<String> motifs, String status) {
        this.lostId = lostId;
        this.foundId = foundId;
        this.score = score;
        this.motifs = motifs;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public Long getLostId() {
        return lostId;
    }

    public Long getFoundId() {
        return foundId;
    }

    public double getScore() {
        return score;
    }

    public List<String> getMotifs() {
        return motifs;
    }

    public String getStatus() {
        return status;
    }

    public void setLostId(Long lostId) {
        this.lostId = lostId;
    }

    public void setFoundId(Long foundId) {
        this.foundId = foundId;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public void setMotifs(List<String> motifs) {
        this.motifs = motifs;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
