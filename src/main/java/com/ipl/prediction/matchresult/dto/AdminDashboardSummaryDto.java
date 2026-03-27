package com.ipl.prediction.matchresult.dto;

public record AdminDashboardSummaryDto(
        long totalUsers,
        long totalPredictions,
        long scoredPredictions,
        long matchesCompleted,
        long matchesPendingResults
) {
}
