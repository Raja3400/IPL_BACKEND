package com.ipl.prediction.prediction;

import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.Team;
import com.ipl.prediction.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "predictions")
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "predicted_winner_team_id", nullable = false)
    private Team predictedWinnerTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "predicted_toss_winner_team_id")
    private Team predictedTossWinnerTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "highest_run_scorer_player_id", nullable = false)
    private Player highestRunScorerPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "highest_wicket_taker_player_id", nullable = false)
    private Player highestWicketTakerPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "most_sixes_player_id", nullable = false)
    private Player mostSixesPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "most_fours_player_id", nullable = false)
    private Player mostFoursPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "most_catches_player_id", nullable = false)
    private Player mostCatchesPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "man_of_match_player_id", nullable = false)
    private Player manOfMatchPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "best_economy_bowler_player_id", nullable = false)
    private Player bestEconomyBowlerPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "longest_six_player_id", nullable = false)
    private Player legacyLongestSixPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "best_striker_player_id", nullable = false)
    private Player bestStrikerPlayer;

    @Column(name = "predicted_team1_score", nullable = false)
    private Integer predictedTeam1Score;

    @Column(name = "predicted_team2_score", nullable = false)
    private Integer predictedTeam2Score;

    @Column(name = "is_locked", nullable = false)
    private boolean locked;

    @Column(name = "points_awarded", nullable = false)
    private Integer pointsAwarded = 0;

    @Column(name = "score_breakdown_json")
    private String scoreBreakdownJson;

    @Column(name = "scored_at")
    private Instant scoredAt;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Prediction() {
    }

    public Prediction(User user, Match match) {
        this.user = user;
        this.match = match;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.submittedAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void applySelections(
            Team predictedWinnerTeam,
            Team predictedTossWinnerTeam,
            Player highestRunScorerPlayer,
            Player highestWicketTakerPlayer,
            Player mostSixesPlayer,
            Player mostFoursPlayer,
            Player mostCatchesPlayer,
            Player manOfMatchPlayer,
            Player bestEconomyBowlerPlayer,
            Player bestStrikerPlayer,
            int predictedTeam1Score,
            int predictedTeam2Score
    ) {
        this.predictedWinnerTeam = predictedWinnerTeam;
        this.predictedTossWinnerTeam = predictedTossWinnerTeam;
        this.highestRunScorerPlayer = highestRunScorerPlayer;
        this.highestWicketTakerPlayer = highestWicketTakerPlayer;
        this.mostSixesPlayer = mostSixesPlayer;
        this.mostFoursPlayer = mostFoursPlayer;
        this.mostCatchesPlayer = mostCatchesPlayer;
        this.manOfMatchPlayer = manOfMatchPlayer;
        this.bestEconomyBowlerPlayer = bestEconomyBowlerPlayer;
        this.legacyLongestSixPlayer = bestEconomyBowlerPlayer;
        this.bestStrikerPlayer = bestStrikerPlayer;
        this.predictedTeam1Score = predictedTeam1Score;
        this.predictedTeam2Score = predictedTeam2Score;
    }

    public void applyScoring(int pointsAwarded, String scoreBreakdownJson, Instant scoredAt) {
        this.pointsAwarded = pointsAwarded;
        this.scoreBreakdownJson = scoreBreakdownJson;
        this.scoredAt = scoredAt;
    }

    public void markLocked() {
        this.locked = true;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Match getMatch() { return match; }
    public Team getPredictedWinnerTeam() { return predictedWinnerTeam; }
    public Team getPredictedTossWinnerTeam() { return predictedTossWinnerTeam; }
    public Player getHighestRunScorerPlayer() { return highestRunScorerPlayer; }
    public Player getHighestWicketTakerPlayer() { return highestWicketTakerPlayer; }
    public Player getMostSixesPlayer() { return mostSixesPlayer; }
    public Player getMostFoursPlayer() { return mostFoursPlayer; }
    public Player getMostCatchesPlayer() { return mostCatchesPlayer; }
    public Player getManOfMatchPlayer() { return manOfMatchPlayer; }
    public Player getBestEconomyBowlerPlayer() { return bestEconomyBowlerPlayer; }
    public Player getLongestSixPlayer() { return legacyLongestSixPlayer != null ? legacyLongestSixPlayer : bestEconomyBowlerPlayer; }
    public Player getBestStrikerPlayer() { return bestStrikerPlayer; }
    public Integer getPredictedTeam1Score() { return predictedTeam1Score; }
    public Integer getPredictedTeam2Score() { return predictedTeam2Score; }
    public boolean isLocked() { return locked; }
    public Integer getPointsAwarded() { return pointsAwarded; }
    public String getScoreBreakdownJson() { return scoreBreakdownJson; }
    public Instant getScoredAt() { return scoredAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
