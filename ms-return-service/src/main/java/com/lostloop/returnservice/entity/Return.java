package com.lostloop.returnservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "returns",
        uniqueConstraints = {
            @UniqueConstraint(name = "uk_return_request_key", columnNames = "request_key")
        })
public class Return {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private Long claimId;

    private Long foundId;
    private Long lostId;
    private Long demandeurId;

    @Column(unique = true)
    private Long activeFoundId;

    private LocalDateTime slot;

    private String pointAccueil;

    private String status;

    private LocalDateTime dateRemise;

    @Column(name = "request_key", nullable = false)
    private String requestKey;

    public Return() {}

    public Return(
            Long claimId,
            Long foundId,
            LocalDateTime slot,
            String pointAccueil,
            String requestKey) {

        this.claimId = claimId;
        this.foundId = foundId;
        this.slot = slot;
        this.pointAccueil = pointAccueil;
        this.requestKey = requestKey;
        this.status = "PLANIFIE";
    }

    public Long getLostId() {
        return lostId;
    }

    public void setLostId(Long id) {
        lostId = id;
    }

    public Long getDemandeurId() {
        return demandeurId;
    }

    public void setDemandeurId(Long id) {
        demandeurId = id;
    }

    public Long getActiveFoundId() {
        return activeFoundId;
    }

    public void setActiveFoundId(Long id) {
        activeFoundId = id;
    }

    public Long getId() {
        return id;
    }

    public Long getClaimId() {
        return claimId;
    }

    public void setClaimId(Long claimId) {
        this.claimId = claimId;
    }

    public Long getFoundId() {
        return foundId;
    }

    public void setFoundId(Long foundId) {
        this.foundId = foundId;
    }

    public LocalDateTime getSlot() {
        return slot;
    }

    public void setSlot(LocalDateTime slot) {
        this.slot = slot;
    }

    public String getPointAccueil() {
        return pointAccueil;
    }

    public void setPointAccueil(String pointAccueil) {
        this.pointAccueil = pointAccueil;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getDateRemise() {
        return dateRemise;
    }

    public void setDateRemise(LocalDateTime dateRemise) {
        this.dateRemise = dateRemise;
    }

    public String getRequestKey() {
        return requestKey;
    }

    public void setRequestKey(String requestKey) {
        this.requestKey = requestKey;
    }
}
