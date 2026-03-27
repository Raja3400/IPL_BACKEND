package com.ipl.prediction.dataimport;

import com.ipl.prediction.common.api.ApiSuccessResponse;
import com.ipl.prediction.dataimport.dto.ImportSummaryDto;
import com.ipl.prediction.dataimport.dto.OfficialIplFullImportResponseDto;
import com.ipl.prediction.dataimport.dto.PlayerRolePatchSummaryDto;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InternalOfficialIplImportController {

    private final OfficialIplImportService officialIplImportService;
    private final PlayerRolePatchService playerRolePatchService;

    public InternalOfficialIplImportController(
            OfficialIplImportService officialIplImportService,
            PlayerRolePatchService playerRolePatchService
    ) {
        this.officialIplImportService = officialIplImportService;
        this.playerRolePatchService = playerRolePatchService;
    }

    @PostMapping("/api/internal/import/ipl/teams")
    public ApiSuccessResponse<ImportSummaryDto> importTeams() {
        return ApiSuccessResponse.of("Official IPL team import completed", officialIplImportService.importTeams());
    }

    @PostMapping("/api/internal/import/ipl/venues")
    public ApiSuccessResponse<ImportSummaryDto> importVenues() {
        return ApiSuccessResponse.of("Official IPL venue import completed", officialIplImportService.importVenues());
    }

    @PostMapping("/api/internal/import/ipl/players")
    public ApiSuccessResponse<ImportSummaryDto> importPlayers() {
        return ApiSuccessResponse.of("Official IPL player import completed", officialIplImportService.importPlayers());
    }

    @PostMapping("/api/internal/import/ipl/player-roles")
    public ApiSuccessResponse<PlayerRolePatchSummaryDto> patchPlayerRoles() {
        return ApiSuccessResponse.of("Official IPL player role patch completed", playerRolePatchService.applyRoleOverrides());
    }

    @PostMapping("/api/internal/import/ipl/matches")
    public ApiSuccessResponse<ImportSummaryDto> importMatches() {
        return ApiSuccessResponse.of("Official IPL match import completed", officialIplImportService.importMatches());
    }

    @PostMapping("/api/internal/import/ipl/squads")
    public ApiSuccessResponse<ImportSummaryDto> importMatchSquads() {
        return ApiSuccessResponse.of("Official IPL squad import completed", officialIplImportService.importMatchSquads());
    }

    @PostMapping("/api/internal/import/ipl/full")
    public ApiSuccessResponse<OfficialIplFullImportResponseDto> importFull() {
        return ApiSuccessResponse.of("Official IPL full import completed", officialIplImportService.importFull());
    }
}
