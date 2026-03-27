package com.ipl.prediction.scoring.dto;

import com.ipl.prediction.match.dto.TeamSummaryDto;
import com.ipl.prediction.match.dto.VenueSummaryDto;

import java.time.LocalDateTime;

public record ScoreMatchSummaryDto(
        Long id,
        Integer matchNumber,
        String stage,
        String status,
        LocalDateTime matchStartTime,
        String timezone,
        TeamSummaryDto team1,
        TeamSummaryDto team2,
        VenueSummaryDto venue
) {
}
