package com.ipl.prediction.dataimport.dto;

import java.util.List;

public record PlayerRefreshSummaryDto(
        int fetched,
        int inserted,
        int updated,
        int markedInactive,
        List<String> ambiguousNames,
        List<String> invalidRoleEntries,
        List<Long> affectedPlayerIds
) {
}
