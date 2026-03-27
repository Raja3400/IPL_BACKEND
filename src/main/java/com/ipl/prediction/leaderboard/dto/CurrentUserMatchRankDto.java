package com.ipl.prediction.leaderboard.dto;

public record CurrentUserMatchRankDto(
        Long matchId,
        Long userId,
        Integer rank,
        Integer pointsAwarded,
        Integer combinedScoreError
) {
}
