package com.ipl.prediction.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "tournaments")
public class Tournament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "season_year", nullable = false)
    private Integer seasonYear;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "external_series_id", length = 128)
    private String externalSeriesId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TournamentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Tournament() {
    }

    public Tournament(String name, Integer seasonYear, LocalDate startDate, LocalDate endDate, TournamentStatus status, String externalSeriesId) {
        updateDetails(name, seasonYear, startDate, endDate, status, externalSeriesId);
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

    public void updateDetails(String name, Integer seasonYear, LocalDate startDate, LocalDate endDate, TournamentStatus status, String externalSeriesId) {
        this.name = name;
        this.seasonYear = seasonYear;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
        this.externalSeriesId = externalSeriesId;
    }

    public void updateStatus(TournamentStatus status) {
        this.status = status;
    }

    public void assignId(Long id) { this.id = id; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Integer getSeasonYear() { return seasonYear; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getExternalSeriesId() { return externalSeriesId; }
    public TournamentStatus getStatus() { return status; }
}
