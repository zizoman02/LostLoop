package com.lostloop.matching.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DeclarationDTO {

    private Long id;
    private Long auteurId;
    private String type;
    private String category;
    private String description;
    private String location;
    private LocalDate date;
    private String status;
    private Integer version;

    public DeclarationDTO() {}

    public Long getId() {
        return id;
    }

    public Long getAuteurId() {
        return auteurId;
    }

    public String getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getStatus() {
        return status;
    }

    public Integer getVersion() {
        return version;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setAuteurId(Long auteurId) {
        this.auteurId = auteurId;
    }

    public void setType(String type) {
        this.type = type;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
