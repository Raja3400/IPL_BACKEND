package com.ipl.prediction.matchresult;

import com.ipl.prediction.common.api.ApiSuccessResponse;
import com.ipl.prediction.matchresult.dto.AdminDashboardSummaryDto;
import com.ipl.prediction.matchresult.dto.MatchResultRequestDto;
import com.ipl.prediction.matchresult.dto.MatchResultResponseDto;
import com.ipl.prediction.matchresult.dto.PendingResultMatchDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/internal")
public class InternalMatchResultController {

    private final MatchResultWorkflowService matchResultWorkflowService;
    private final MatchResultService matchResultService;

    public InternalMatchResultController(
            MatchResultWorkflowService matchResultWorkflowService,
            MatchResultService matchResultService
    ) {
        this.matchResultWorkflowService = matchResultWorkflowService;
        this.matchResultService = matchResultService;
    }

    @PostMapping("/match-results")
    public ApiSuccessResponse<MatchResultResponseDto> createMatchResult(@Valid @RequestBody MatchResultRequestDto request) {
        return ApiSuccessResponse.of("Match result created successfully. Automatic scoring processed where applicable.", matchResultWorkflowService.createMatchResult(request));
    }

    @PutMapping("/match-results/{matchId}")
    public ApiSuccessResponse<MatchResultResponseDto> updateMatchResult(
            @PathVariable Long matchId,
            @Valid @RequestBody MatchResultRequestDto request
    ) {
        return ApiSuccessResponse.of("Match result updated successfully. Automatic scoring processed where applicable.", matchResultWorkflowService.updateMatchResult(matchId, request));
    }

    @GetMapping("/match-results/{matchId}")
    public ApiSuccessResponse<MatchResultResponseDto> getMatchResult(@PathVariable Long matchId) {
        return ApiSuccessResponse.of("Match result fetched successfully", matchResultService.getMatchResult(matchId));
    }

    @GetMapping("/matches/pending-results")
    public ApiSuccessResponse<List<PendingResultMatchDto>> getPendingResults() {
        return ApiSuccessResponse.of("Pending result matches fetched successfully", matchResultWorkflowService.getPendingResults());
    }

    @GetMapping("/dashboard/summary")
    public ApiSuccessResponse<AdminDashboardSummaryDto> getDashboardSummary() {
        return ApiSuccessResponse.of("Admin dashboard summary fetched successfully", matchResultWorkflowService.getAdminDashboardSummary());
    }
}
