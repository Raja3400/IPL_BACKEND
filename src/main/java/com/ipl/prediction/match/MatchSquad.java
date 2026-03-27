package com.ipl.prediction.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "match_squads")
public class MatchSquad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "is_playing_xi")
    private Boolean playingXi;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected MatchSquad() {
    }

    public MatchSquad(Match match, Team team, Player player, Boolean playingXi) {
        this.match = match;
        this.team = team;
        this.player = player;
        this.playingXi = playingXi;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public void updatePlayingXi(Boolean playingXi) {
        this.playingXi = playingXi;
    }

    public void updateDetails(Match match, Team team, Player player, Boolean playingXi) {
        this.match = match;
        this.team = team;
        this.player = player;
        this.playingXi = playingXi;
    }
    public void assignId(Long id) { this.id = id; }

    public Long getId() { return id; }
    public Match getMatch() { return match; }
    public Team getTeam() { return team; }
    public Player getPlayer() { return player; }
    public Boolean isPlayingXi() { return playingXi; }
}
