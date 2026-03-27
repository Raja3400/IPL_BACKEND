package com.ipl.prediction.match.dto;

import java.time.LocalDateTime;
import java.util.List;

public record MatchDetailDto(
        Long id,
        Integer matchNumber,
        String stage,
        String status,
        LocalDateTime matchStartTime,
        String timezone,
        TeamSummaryDto team1,
        TeamSummaryDto team2,
        VenueSummaryDto venue,
        List<MatchPlayerDto> players
) {
}
