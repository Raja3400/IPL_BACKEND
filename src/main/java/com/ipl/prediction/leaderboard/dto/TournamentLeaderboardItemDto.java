package com.ipl.prediction.leaderboard.dto;

public record TournamentLeaderboardItemDto(
        int rank,
        Long userId,
        String userName,
        String city,
        String state,
        String country,
        Integer totalPoints,
        long matchesPredicted,
        long matchesScored,
        Integer totalCombinedScoreError,
        boolean currentUser
) {
}
