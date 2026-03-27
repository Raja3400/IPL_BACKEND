package com.ipl.prediction.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "teams")
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "short_name", nullable = false, length = 20)
    private String shortName;

    @Column(nullable = false, length = 10, unique = true)
    private String code;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(name = "external_team_id", length = 128)
    private String externalTeamId;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Team() {
    }

    public Team(String name, String shortName, String code, String city, boolean active, String externalTeamId) {
        updateDetails(name, shortName, code, city, active, externalTeamId);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateDetails(String name, String shortName, String code, String city, boolean active, String externalTeamId) {
        this.name = name;
        this.shortName = shortName;
        this.code = code;
        this.city = city;
        this.active = active;
        this.externalTeamId = externalTeamId;
    }

    public void updateExternalTeamId(String externalTeamId) {
        this.externalTeamId = externalTeamId;
    }

    public void assignId(Long id) { this.id = id; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getShortName() { return shortName; }
    public String getCode() { return code; }
    public String getCity() { return city; }
    public String getExternalTeamId() { return externalTeamId; }
    public boolean isActive() { return active; }
}
