package com.ipl.prediction.leaderboard.dto;

import com.ipl.prediction.scoring.dto.ScoreMatchSummaryDto;

import java.util.List;

public record MatchLeaderboardResponseDto(
        Long matchId,
        ScoreMatchSummaryDto matchSummary,
        LeaderboardFiltersDto filtersApplied,
        boolean leaderboardAvailable,
        String availabilityMessage,
        long totalEntries,
        int page,
        int size,
        List<MatchLeaderboardItemDto> items,
        CurrentUserMatchRankDto currentUserRank
) {
}
