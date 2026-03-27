package com.ipl.prediction.dataimport.dto;

public record OfficialIplFullImportResponseDto(
        ImportSummaryDto tournament,
        ImportSummaryDto teams,
        ImportSummaryDto venues,
        ImportSummaryDto players,
        ImportSummaryDto matches,
        ImportSummaryDto matchSquads
) {
}