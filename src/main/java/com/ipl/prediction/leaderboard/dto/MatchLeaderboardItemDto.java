package com.ipl.prediction.leaderboard.dto;

import java.time.Instant;

public record MatchLeaderboardItemDto(
        Integer rank,
        Long userId,
        String userName,
        String city,
        String state,
        String country,
        Integer pointsAwarded,
        Integer combinedScoreError,
        Instant submittedAt,
        boolean currentUser
) {
}
