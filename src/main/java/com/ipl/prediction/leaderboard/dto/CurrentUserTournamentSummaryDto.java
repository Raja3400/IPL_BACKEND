package com.ipl.prediction.leaderboard.dto;

public record CurrentUserTournamentSummaryDto(
        Long userId,
        String userName,
        Integer rank,
        Integer totalPoints,
        long matchesPredicted,
        long matchesScored,
        Integer totalCombinedScoreError
) {
}
