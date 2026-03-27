package com.ipl.prediction.leaderboard;

import com.ipl.prediction.auth.security.AuthenticatedUser;
import com.ipl.prediction.common.api.ApiSuccessResponse;
import com.ipl.prediction.leaderboard.dto.MatchLeaderboardResponseDto;
import com.ipl.prediction.leaderboard.dto.TournamentLeaderboardResponseDto;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LeaderboardController {

    private final LeaderboardService leaderboardService;
    private final TournamentLeaderboardService tournamentLeaderboardService;

    public LeaderboardController(
            LeaderboardService leaderboardService,
            TournamentLeaderboardService tournamentLeaderboardService
    ) {
        this.leaderboardService = leaderboardService;
        this.tournamentLeaderboardService = tournamentLeaderboardService;
    }

    @GetMapping("/api/leaderboards/matches/{matchId}")
    public ApiSuccessResponse<MatchLeaderboardResponseDto> getMatchLeaderboard(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable("matchId") Long matchId,
            @RequestParam(name = "country", required = false) String country,
            @RequestParam(name = "state", required = false) String state,
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiSuccessResponse.of(
                "Match leaderboard fetched successfully",
                leaderboardService.getMatchLeaderboard(matchId, authenticatedUser.id(), country, state, city, page, size)
        );
    }

    @GetMapping("/api/leaderboards/tournament")
    public ApiSuccessResponse<TournamentLeaderboardResponseDto> getTournamentLeaderboard(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(name = "country", required = false) String country,
            @RequestParam(name = "state", required = false) String state,
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiSuccessResponse.of(
                "Tournament leaderboard fetched successfully",
                tournamentLeaderboardService.getTournamentLeaderboard(authenticatedUser.id(), country, state, city, page, size)
        );
    }
}
