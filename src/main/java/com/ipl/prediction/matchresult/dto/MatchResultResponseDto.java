package com.ipl.prediction.matchresult.dto;

import com.ipl.prediction.match.dto.MatchPlayerDto;
import com.ipl.prediction.match.dto.TeamSummaryDto;

import java.time.Instant;

public record MatchResultResponseDto(
        Long id,
        Long matchId,
        String resultStatus,
        TeamSummaryDto actualWinnerTeam,
        TeamSummaryDto actualTossWinnerTeam,
        MatchPlayerDto highestRunScorerPlayer,
        MatchPlayerDto highestWicketTakerPlayer,
        MatchPlayerDto mostSixesPlayer,
        MatchPlayerDto mostFoursPlayer,
        MatchPlayerDto mostCatchesPlayer,
        MatchPlayerDto manOfMatchPlayer,
        MatchPlayerDto bestEconomyBowlerPlayer,
        MatchPlayerDto longestSixPlayer,
        MatchPlayerDto bestStrikerPlayer,
        Integer actualTeam1Score,
        Integer actualTeam2Score,
        MatchResultMatchSummaryDto match,
        Instant createdAt,
        Instant updatedAt
) {
}
