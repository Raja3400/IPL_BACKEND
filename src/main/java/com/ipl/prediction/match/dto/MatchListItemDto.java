package com.ipl.prediction.match.dto;

import java.time.LocalDateTime;

public record MatchListItemDto(
        Long id,
        Integer matchNumber,
        String stage,
        TeamSummaryDto team1,
        TeamSummaryDto team2,
        VenueSummaryDto venue,
        LocalDateTime matchStartTime,
        String timezone,
        String status
) {
}
