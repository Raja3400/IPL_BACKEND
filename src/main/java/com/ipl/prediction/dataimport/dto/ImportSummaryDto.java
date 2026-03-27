package com.ipl.prediction.dataimport.dto;

import java.util.List;

public record ImportSummaryDto(
        String operation,
        int fetched,
        int inserted,
        int updated,
        int failed,
        String message,
        List<Long> entityIds
) {
}