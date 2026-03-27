package com.ipl.prediction.scoring.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

public record PredictionScoreResponseDto(
        Long predictionId,
        Long matchId,
        Integer pointsAwarded,
        Integer totalPoints,
        JsonNode scoreBreakdown,
        Instant scoredAt,
        String resultStatus,
        ScoreMatchSummaryDto matchSummary,
        PredictionSelectionDetailDto myPrediction,
        ActualResultDetailDto actualResult
) {
}
