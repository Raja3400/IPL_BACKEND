package com.ipl.prediction.dataimport.dto;

import java.util.List;

public record MatchSquadRegenerationSummaryDto(
        int upcomingMatchesProcessed,
        int inserted,
        int updated,
        int deleted,
        int regeneratedRows,
        List<Long> processedMatchIds
) {
}
