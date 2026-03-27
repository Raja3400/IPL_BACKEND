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
import java.time.LocalDateTime;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @Column(name = "match_number", nullable = false)
    private Integer matchNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MatchStage stage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team1_id", nullable = false)
    private Team team1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team2_id", nullable = false)
    private Team team2;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "external_match_id", length = 128)
    private String externalMatchId;

    @Column(name = "match_start_time", nullable = false)
    private LocalDateTime matchStartTime;

    @Column(nullable = false, length = 50)
    private String timezone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MatchStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Match() {
    }

    public Match(
            Tournament tournament,
            Integer matchNumber,
            MatchStage stage,
            Team team1,
            Team team2,
            Venue venue,
            LocalDateTime matchStartTime,
            String timezone,
            MatchStatus status,
            String externalMatchId
    ) {
        updateDetails(tournament, matchNumber, stage, team1, team2, venue, matchStartTime, timezone, status, externalMatchId);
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

    public void updateDetails(
            Tournament tournament,
            Integer matchNumber,
            MatchStage stage,
            Team team1,
            Team team2,
            Venue venue,
            LocalDateTime matchStartTime,
            String timezone,
            MatchStatus status,
            String externalMatchId
    ) {
        this.tournament = tournament;
        this.matchNumber = matchNumber;
        this.stage = stage;
        this.team1 = team1;
        this.team2 = team2;
        this.venue = venue;
        this.matchStartTime = matchStartTime;
        this.timezone = timezone;
        this.status = status;
        this.externalMatchId = externalMatchId;
    }

    public void assignId(Long id) { this.id = id; }

    public Long getId() { return id; }
    public Tournament getTournament() { return tournament; }
    public Integer getMatchNumber() { return matchNumber; }
    public MatchStage getStage() { return stage; }
    public Team getTeam1() { return team1; }
    public Team getTeam2() { return team2; }
    public Venue getVenue() { return venue; }
    public String getExternalMatchId() { return externalMatchId; }
    public LocalDateTime getMatchStartTime() { return matchStartTime; }
    public String getTimezone() { return timezone; }
    public MatchStatus getStatus() { return status; }

    public void updateStatus(MatchStatus status) {
        this.status = status;
    }
}
