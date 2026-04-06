package com.ipl.prediction.scoring.dto;

import com.ipl.prediction.match.dto.MatchPlayerDto;
import com.ipl.prediction.match.dto.TeamSummaryDto;

public record ActualResultDetailDto(
        String resultStatus,
        TeamSummaryDto winnerTeam,
        TeamSummaryDto tossWinnerTeam,
        MatchPlayerDto highestRunScorerPlayer,
        MatchPlayerDto highestWicketTakerPlayer,
        MatchPlayerDto mostSixesPlayer,
        MatchPlayerDto mostFoursPlayer,
        MatchPlayerDto mostCatchesPlayer,
        MatchPlayerDto manOfMatchPlayer,
        MatchPlayerDto bestEconomyBowlerPlayer,
        MatchPlayerDto longestSixPlayer,
        MatchPlayerDto bestStrikerPlayer,
        Integer team1Score,
        Integer team2Score
) {
}
