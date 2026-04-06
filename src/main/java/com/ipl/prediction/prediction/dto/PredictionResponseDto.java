package com.ipl.prediction.prediction.dto;

import com.ipl.prediction.match.dto.MatchPlayerDto;
import com.ipl.prediction.match.dto.TeamSummaryDto;

import java.time.Instant;
import java.time.LocalDateTime;

public record PredictionResponseDto(
        Long id,
        Long matchId,
        Integer matchNumber,
        String matchStatus,
        LocalDateTime matchStartTime,
        TeamSummaryDto team1,
        TeamSummaryDto team2,
        TeamSummaryDto predictedWinnerTeam,
        TeamSummaryDto predictedTossWinnerTeam,
        MatchPlayerDto highestRunScorerPlayer,
        MatchPlayerDto highestWicketTakerPlayer,
        MatchPlayerDto mostSixesPlayer,
        MatchPlayerDto mostFoursPlayer,
        MatchPlayerDto mostCatchesPlayer,
        MatchPlayerDto manOfMatchPlayer,
        MatchPlayerDto bestEconomyBowlerPlayer,
        MatchPlayerDto longestSixPlayer,
        MatchPlayerDto bestStrikerPlayer,
        Integer predictedTeam1Score,
        Integer predictedTeam2Score,
        boolean isLocked,
        boolean isTossWinnerLocked,
        Integer pointsAwarded,
        Instant scoredAt,
        Instant submittedAt,
        Instant updatedAt
) {
}
