package com.ipl.prediction.matchresult.dto;

import com.ipl.prediction.match.dto.TeamSummaryDto;

import java.time.LocalDateTime;

public record PendingResultMatchDto(
        Long matchId,
        Integer matchNumber,
        String stage,
        String status,
        LocalDateTime matchStartTime,
        TeamSummaryDto team1,
        TeamSummaryDto team2,
        String venueName,
        String venueCity,
        boolean resultExists,
        String resultStatus
) {
}
