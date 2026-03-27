package com.ipl.prediction.match;

import com.ipl.prediction.common.api.ApiSuccessResponse;
import com.ipl.prediction.match.dto.MatchDetailDto;
import com.ipl.prediction.match.dto.MatchListItemDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public ApiSuccessResponse<List<MatchListItemDto>> listMatches() {
        return ApiSuccessResponse.of("Matches fetched successfully", matchService.listMatches());
    }

    @GetMapping("/{id}")
    public ApiSuccessResponse<MatchDetailDto> getMatchDetails(@PathVariable("id") Long id) {
        return ApiSuccessResponse.of("Match details fetched successfully", matchService.getMatchDetails(id));
    }
}
