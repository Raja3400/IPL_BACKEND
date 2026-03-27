package com.ipl.prediction.prediction;

import com.ipl.prediction.auth.security.AuthenticatedUser;
import com.ipl.prediction.common.api.ApiSuccessResponse;
import com.ipl.prediction.prediction.dto.PredictionRequestDto;
import com.ipl.prediction.prediction.dto.PredictionResponseDto;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/predictions")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping
    public ApiSuccessResponse<PredictionResponseDto> createPrediction(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody PredictionRequestDto request
    ) {
        return ApiSuccessResponse.of("Prediction created successfully", predictionService.createPrediction(authenticatedUser.id(), request));
    }

    @PutMapping("/{matchId}")
    public ApiSuccessResponse<PredictionResponseDto> updatePrediction(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable("matchId") Long matchId,
            @Valid @RequestBody PredictionRequestDto request
    ) {
        return ApiSuccessResponse.of("Prediction updated successfully", predictionService.updatePrediction(authenticatedUser.id(), matchId, request));
    }

    @GetMapping("/me")
    public ApiSuccessResponse<List<PredictionResponseDto>> getMyPredictions(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser
    ) {
        return ApiSuccessResponse.of("Predictions fetched successfully", predictionService.getMyPredictions(authenticatedUser.id()));
    }

    @GetMapping("/{matchId}")
    public ApiSuccessResponse<PredictionResponseDto> getPredictionForMatch(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable("matchId") Long matchId
    ) {
        return ApiSuccessResponse.of("Prediction fetched successfully", predictionService.getPredictionForMatch(authenticatedUser.id(), matchId));
    }
}
