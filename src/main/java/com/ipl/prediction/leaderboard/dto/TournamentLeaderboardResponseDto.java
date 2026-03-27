package com.ipl.prediction.leaderboard.dto;

import java.util.List;

public record TournamentLeaderboardResponseDto(
        LeaderboardFiltersDto filtersApplied,
        long totalEntries,
        int page,
        int size,
        List<TournamentLeaderboardItemDto> items,
        CurrentUserTournamentSummaryDto currentUserSummary,
        String message
) {
}
