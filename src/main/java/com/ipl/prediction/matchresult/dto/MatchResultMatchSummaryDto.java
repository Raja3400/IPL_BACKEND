package com.ipl.prediction.matchresult.dto;

import com.ipl.prediction.match.dto.TeamSummaryDto;

import java.time.LocalDateTime;

public record MatchResultMatchSummaryDto(
        Long id,
        Integer matchNumber,
        String status,
        TeamSummaryDto team1,
        TeamSummaryDto team2,
        LocalDateTime matchStartTime
) {
}
