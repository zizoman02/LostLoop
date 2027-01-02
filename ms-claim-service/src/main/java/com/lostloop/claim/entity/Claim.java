package com.lostloop.claim.entity;

import jakarta.persistence.*;

import java.time.*;

@Entity
@Table(name = "claims")
public class Claim {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long lostId;

    @Column(nullable = false)
    private Long foundId;

    @Column(nullable = false)
    private Long demandeurId;

    @Column(nullable = false, length = 5000)
    private String proof;

    @Column(nullable = false)
    private String decision;

    @Column(length = 1000)
    private String motif;

    private LocalDateTime dateDecision;

    @Column(unique = true)
    private Long acceptedFoundId;

    @Version private Integer version;

    public Claim() {}

    public Long getId() {
        return id;
    }

    public Long getLostId() {
        return lostId;
    }

    public void setLostId(Long value) {
        lostId = value;
    }

    public Long getFoundId() {
        return foundId;
    }

    public void setFoundId(Long value) {
        foundId = value;
    }

    public Long getDemandeurId() {
        return demandeurId;
    }

    public void setDemandeurId(Long value) {
        demandeurId = value;
    }

    public String getProof() {
        return proof;
    }

    public void setProof(String value) {
        proof = value;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String value) {
        decision = value;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String value) {
        motif = value;
    }

    public LocalDateTime getDateDecision() {
        return dateDecision;
    }

    public void setDateDecision(LocalDateTime value) {
        dateDecision = value;
    }

    public Long getAcceptedFoundId() {
        return acceptedFoundId;
    }

    public void setAcceptedFoundId(Long value) {
        acceptedFoundId = value;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer value) {
        version = value;
    }
}
