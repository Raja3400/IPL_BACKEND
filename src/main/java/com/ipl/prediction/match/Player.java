package com.ipl.prediction.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "players")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "external_player_id", length = 128)
    private String externalPlayerId;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PlayerRole role;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Player() {
    }

    public Player(String fullName, Team team, PlayerRole role, boolean active, String externalPlayerId) {
        updateProfile(fullName, team, role, active, externalPlayerId);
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

    public void updateProfile(String fullName, Team team, PlayerRole role, boolean active, String externalPlayerId) {
        this.fullName = fullName;
        this.team = team;
        this.role = role;
        this.active = active;
        this.externalPlayerId = externalPlayerId;
    }

    public void updateRole(PlayerRole role) {
        this.role = role;
    }

    public void assignId(Long id) { this.id = id; }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public Team getTeam() { return team; }
    public String getExternalPlayerId() { return externalPlayerId; }
    public PlayerRole getRole() { return role; }
    public boolean isActive() { return active; }
}

