package com.ipl.prediction.scoring.dto;

public record ScoringRunResponseDto(
        Long matchId,
        int processedPredictions,
        int skippedPredictions,
        String resultStatus,
        String message
) {
}
