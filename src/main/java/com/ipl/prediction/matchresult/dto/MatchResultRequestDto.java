package com.ipl.prediction.matchresult.dto;

import com.ipl.prediction.matchresult.ResultStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MatchResultRequestDto(
        @NotNull(message = "matchId is required")
        @Positive(message = "matchId must be positive")
        Long matchId,

        @Positive(message = "actualWinnerTeamId must be positive")
        Long actualWinnerTeamId,

        @Positive(message = "actualTossWinnerTeamId must be positive")
        Long actualTossWinnerTeamId,

        @Positive(message = "highestRunScorerPlayerId must be positive")
        Long highestRunScorerPlayerId,

        @Positive(message = "highestWicketTakerPlayerId must be positive")
        Long highestWicketTakerPlayerId,

        @Positive(message = "mostSixesPlayerId must be positive")
        Long mostSixesPlayerId,

        @Positive(message = "mostFoursPlayerId must be positive")
        Long mostFoursPlayerId,

        @Positive(message = "mostCatchesPlayerId must be positive")
        Long mostCatchesPlayerId,

        @Positive(message = "manOfMatchPlayerId must be positive")
        Long manOfMatchPlayerId,

        @Positive(message = "bestEconomyBowlerPlayerId must be positive")
        Long bestEconomyBowlerPlayerId,

        @Positive(message = "longestSixPlayerId must be positive")
        Long longestSixPlayerId,

        @Positive(message = "bestStrikerPlayerId must be positive")
        Long bestStrikerPlayerId,

        @Min(value = 0, message = "actualTeam1Score must be at least 0")
        @Max(value = 350, message = "actualTeam1Score must be at most 350")
        Integer actualTeam1Score,

        @Min(value = 0, message = "actualTeam2Score must be at least 0")
        @Max(value = 350, message = "actualTeam2Score must be at most 350")
        Integer actualTeam2Score,

        @NotNull(message = "resultStatus is required")
        ResultStatus resultStatus
) {
}
