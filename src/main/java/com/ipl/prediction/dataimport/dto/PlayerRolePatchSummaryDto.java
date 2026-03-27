package com.ipl.prediction.dataimport.dto;

import java.util.List;

public record PlayerRolePatchSummaryDto(
        int totalOverrides,
        int applied,
        int unchanged,
        List<String> unmatchedNames,
        List<String> invalidRoleEntries
) {
}
