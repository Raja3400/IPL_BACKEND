package com.ipl.prediction.prediction.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PredictionRequestDto(
        @NotNull(message = "matchId is required")
        @Positive(message = "matchId must be positive")
        Long matchId,

        @NotNull(message = "predictedWinnerTeamId is required")
        @Positive(message = "predictedWinnerTeamId must be positive")
        Long predictedWinnerTeamId,

        @NotNull(message = "predictedTossWinnerTeamId is required")
        @Positive(message = "predictedTossWinnerTeamId must be positive")
        Long predictedTossWinnerTeamId,

        @NotNull(message = "highestRunScorerPlayerId is required")
        @Positive(message = "highestRunScorerPlayerId must be positive")
        Long highestRunScorerPlayerId,

        @NotNull(message = "highestWicketTakerPlayerId is required")
        @Positive(message = "highestWicketTakerPlayerId must be positive")
        Long highestWicketTakerPlayerId,

        @NotNull(message = "mostSixesPlayerId is required")
        @Positive(message = "mostSixesPlayerId must be positive")
        Long mostSixesPlayerId,

        @NotNull(message = "mostFoursPlayerId is required")
        @Positive(message = "mostFoursPlayerId must be positive")
        Long mostFoursPlayerId,

        @NotNull(message = "mostCatchesPlayerId is required")
        @Positive(message = "mostCatchesPlayerId must be positive")
        Long mostCatchesPlayerId,

        @NotNull(message = "manOfMatchPlayerId is required")
        @Positive(message = "manOfMatchPlayerId must be positive")
        Long manOfMatchPlayerId,

        @NotNull(message = "longestSixPlayerId is required")
        @Positive(message = "longestSixPlayerId must be positive")
        Long longestSixPlayerId,

        @NotNull(message = "bestStrikerPlayerId is required")
        @Positive(message = "bestStrikerPlayerId must be positive")
        Long bestStrikerPlayerId,

        @NotNull(message = "predictedTeam1Score is required")
        @Min(value = 0, message = "predictedTeam1Score must be at least 0")
        @Max(value = 300, message = "predictedTeam1Score must be at most 300")
        Integer predictedTeam1Score,

        @NotNull(message = "predictedTeam2Score is required")
        @Min(value = 0, message = "predictedTeam2Score must be at least 0")
        @Max(value = 300, message = "predictedTeam2Score must be at most 300")
        Integer predictedTeam2Score
) {
}
