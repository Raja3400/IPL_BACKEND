package com.ipl.prediction.matchresult;

import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.Team;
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
@Table(name = "match_results")
public class MatchResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actual_winner_team_id")
    private Team actualWinnerTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actual_toss_winner_team_id")
    private Team actualTossWinnerTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "highest_run_scorer_player_id")
    private Player highestRunScorerPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "highest_wicket_taker_player_id")
    private Player highestWicketTakerPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "most_sixes_player_id")
    private Player mostSixesPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "most_fours_player_id")
    private Player mostFoursPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "most_catches_player_id")
    private Player mostCatchesPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "man_of_match_player_id")
    private Player manOfMatchPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "best_economy_bowler_player_id")
    private Player bestEconomyBowlerPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "longest_six_player_id")
    private Player legacyLongestSixPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "best_striker_player_id")
    private Player bestStrikerPlayer;

    @Column(name = "actual_team1_score")
    private Integer actualTeam1Score;

    @Column(name = "actual_team2_score")
    private Integer actualTeam2Score;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_status", nullable = false, length = 20)
    private ResultStatus resultStatus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MatchResult() {
    }

    public MatchResult(Match match) {
        this.match = match;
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

    public void applyResult(
            Team actualWinnerTeam,
            Team actualTossWinnerTeam,
            Player highestRunScorerPlayer,
            Player highestWicketTakerPlayer,
            Player mostSixesPlayer,
            Player mostFoursPlayer,
            Player mostCatchesPlayer,
            Player manOfMatchPlayer,
            Player bestEconomyBowlerPlayer,
            Player bestStrikerPlayer,
            Integer actualTeam1Score,
            Integer actualTeam2Score,
            ResultStatus resultStatus
    ) {
        this.actualWinnerTeam = actualWinnerTeam;
        this.actualTossWinnerTeam = actualTossWinnerTeam;
        this.highestRunScorerPlayer = highestRunScorerPlayer;
        this.highestWicketTakerPlayer = highestWicketTakerPlayer;
        this.mostSixesPlayer = mostSixesPlayer;
        this.mostFoursPlayer = mostFoursPlayer;
        this.mostCatchesPlayer = mostCatchesPlayer;
        this.manOfMatchPlayer = manOfMatchPlayer;
        this.bestEconomyBowlerPlayer = bestEconomyBowlerPlayer;
        this.legacyLongestSixPlayer = bestEconomyBowlerPlayer;
        this.bestStrikerPlayer = bestStrikerPlayer;
        this.actualTeam1Score = actualTeam1Score;
        this.actualTeam2Score = actualTeam2Score;
        this.resultStatus = resultStatus;
    }

    public Long getId() { return id; }
    public Match getMatch() { return match; }
    public Team getActualWinnerTeam() { return actualWinnerTeam; }
    public Team getActualTossWinnerTeam() { return actualTossWinnerTeam; }
    public Player getHighestRunScorerPlayer() { return highestRunScorerPlayer; }
    public Player getHighestWicketTakerPlayer() { return highestWicketTakerPlayer; }
    public Player getMostSixesPlayer() { return mostSixesPlayer; }
    public Player getMostFoursPlayer() { return mostFoursPlayer; }
    public Player getMostCatchesPlayer() { return mostCatchesPlayer; }
    public Player getManOfMatchPlayer() { return manOfMatchPlayer; }
    public Player getBestEconomyBowlerPlayer() { return bestEconomyBowlerPlayer; }
    public Player getLongestSixPlayer() { return legacyLongestSixPlayer != null ? legacyLongestSixPlayer : bestEconomyBowlerPlayer; }
    public Player getBestStrikerPlayer() { return bestStrikerPlayer; }
    public Integer getActualTeam1Score() { return actualTeam1Score; }
    public Integer getActualTeam2Score() { return actualTeam2Score; }
    public ResultStatus getResultStatus() { return resultStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
