package com.ipl.prediction.scoring;

import com.ipl.prediction.auth.security.AuthenticatedUser;
import com.ipl.prediction.common.api.ApiSuccessResponse;
import com.ipl.prediction.scoring.dto.PredictionScoreResponseDto;
import com.ipl.prediction.scoring.dto.ScoringRunResponseDto;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ScoringController {

    private final ScoringService scoringService;

    public ScoringController(ScoringService scoringService) {
        this.scoringService = scoringService;
    }

    @PostMapping("/api/internal/scoring/run/{matchId}")
    public ApiSuccessResponse<ScoringRunResponseDto> runScoring(@PathVariable("matchId") Long matchId) {
        return ApiSuccessResponse.of("Scoring run completed", scoringService.scoreMatch(matchId));
    }

    @GetMapping("/api/predictions/{matchId}/score")
    public ApiSuccessResponse<PredictionScoreResponseDto> getPredictionScore(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable("matchId") Long matchId
    ) {
        return ApiSuccessResponse.of("Prediction score fetched successfully", scoringService.getPredictionScore(authenticatedUser.id(), matchId));
    }
}
