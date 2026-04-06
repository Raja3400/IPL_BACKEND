package com.ipl.prediction.matchresult;

import com.ipl.prediction.common.exception.NotFoundException;
import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.MatchRepository;
import com.ipl.prediction.match.MatchSquadRepository;
import com.ipl.prediction.match.MatchStatus;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.PlayerRepository;
import com.ipl.prediction.match.Team;
import com.ipl.prediction.match.TeamRepository;
import com.ipl.prediction.match.dto.MatchPlayerDto;
import com.ipl.prediction.match.dto.TeamSummaryDto;
import com.ipl.prediction.matchresult.dto.MatchResultMatchSummaryDto;
import com.ipl.prediction.matchresult.dto.MatchResultRequestDto;
import com.ipl.prediction.matchresult.dto.MatchResultResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatchResultService {

    private final MatchResultRepository matchResultRepository;
    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final MatchSquadRepository matchSquadRepository;

    public MatchResultService(
            MatchResultRepository matchResultRepository,
            MatchRepository matchRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            MatchSquadRepository matchSquadRepository
    ) {
        this.matchResultRepository = matchResultRepository;
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.matchSquadRepository = matchSquadRepository;
    }

    @Transactional
    public MatchResultResponseDto createMatchResult(MatchResultRequestDto request) {
        Match match = getMatch(request.matchId());
        if (matchResultRepository.existsByMatchId(request.matchId())) {
            throw new IllegalArgumentException("Match result already exists for this match");
        }

        MatchResult matchResult = new MatchResult(match);
        applyResult(matchResult, match, request);
        syncMatchStatus(match, request.resultStatus());
        return toResponse(matchResultRepository.save(matchResult));
    }

    @Transactional
    public MatchResultResponseDto updateMatchResult(Long matchId, MatchResultRequestDto request) {
        if (!matchId.equals(request.matchId())) {
            throw new IllegalArgumentException("matchId in path and payload must match");
        }

        MatchResult matchResult = matchResultRepository.findByMatchId(matchId)
                .orElseThrow(() -> new NotFoundException("Match result not found"));

        applyResult(matchResult, matchResult.getMatch(), request);
        syncMatchStatus(matchResult.getMatch(), request.resultStatus());
        return toResponse(matchResultRepository.save(matchResult));
    }

    @Transactional(readOnly = true)
    public MatchResultResponseDto getMatchResult(Long matchId) {
        return matchResultRepository.findByMatchId(matchId)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Match result not found"));
    }

    private Match getMatch(Long matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new NotFoundException("Match not found"));
    }

    private void applyResult(MatchResult matchResult, Match match, MatchResultRequestDto request) {
        validateStatusPayload(request);

        Team actualWinnerTeam = validateTeam(match, request.actualWinnerTeamId(), "actualWinnerTeamId");
        Team actualTossWinnerTeam = validateTeam(match, request.actualTossWinnerTeamId(), "actualTossWinnerTeamId");
        Player highestRunScorerPlayer = validateMatchPlayer(match.getId(), request.highestRunScorerPlayerId(), "highestRunScorerPlayerId");
        Player highestWicketTakerPlayer = validateMatchPlayer(match.getId(), request.highestWicketTakerPlayerId(), "highestWicketTakerPlayerId");
        Player mostSixesPlayer = validateMatchPlayer(match.getId(), request.mostSixesPlayerId(), "mostSixesPlayerId");
        Player mostFoursPlayer = validateMatchPlayer(match.getId(), request.mostFoursPlayerId(), "mostFoursPlayerId");
        Player mostCatchesPlayer = validateMatchPlayer(match.getId(), request.mostCatchesPlayerId(), "mostCatchesPlayerId");
        Player manOfMatchPlayer = validateMatchPlayer(match.getId(), request.manOfMatchPlayerId(), "manOfMatchPlayerId");
        Player bestEconomyBowlerPlayer = validateMatchPlayer(match.getId(), resolveBestEconomyBowlerPlayerId(request), "bestEconomyBowlerPlayerId");
        Player bestStrikerPlayer = validateMatchPlayer(match.getId(), request.bestStrikerPlayerId(), "bestStrikerPlayerId");

        matchResult.applyResult(
                actualWinnerTeam,
                actualTossWinnerTeam,
                highestRunScorerPlayer,
                highestWicketTakerPlayer,
                mostSixesPlayer,
                mostFoursPlayer,
                mostCatchesPlayer,
                manOfMatchPlayer,
                bestEconomyBowlerPlayer,
                bestStrikerPlayer,
                request.actualTeam1Score(),
                request.actualTeam2Score(),
                request.resultStatus()
        );
    }

    private Long resolveBestEconomyBowlerPlayerId(MatchResultRequestDto request) {
        return request.bestEconomyBowlerPlayerId() != null
                ? request.bestEconomyBowlerPlayerId()
                : request.longestSixPlayerId();
    }

    private void validateStatusPayload(MatchResultRequestDto request) {
        if (request.resultStatus() == ResultStatus.FINAL) {
            requireField(request.actualWinnerTeamId(), "actualWinnerTeamId");
            requireField(request.actualTossWinnerTeamId(), "actualTossWinnerTeamId");
            requireField(request.highestRunScorerPlayerId(), "highestRunScorerPlayerId");
            requireField(request.highestWicketTakerPlayerId(), "highestWicketTakerPlayerId");
            requireField(request.mostSixesPlayerId(), "mostSixesPlayerId");
            requireField(request.mostFoursPlayerId(), "mostFoursPlayerId");
            requireField(request.mostCatchesPlayerId(), "mostCatchesPlayerId");
            requireField(request.manOfMatchPlayerId(), "manOfMatchPlayerId");
            requireField(resolveBestEconomyBowlerPlayerId(request), "bestEconomyBowlerPlayerId");
            requireField(request.bestStrikerPlayerId(), "bestStrikerPlayerId");
            requireField(request.actualTeam1Score(), "actualTeam1Score");
            requireField(request.actualTeam2Score(), "actualTeam2Score");
        }
    }

    private void requireField(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required when resultStatus is FINAL");
        }
    }

    private Team validateTeam(Match match, Long teamId, String fieldName) {
        if (teamId == null) {
            return null;
        }

        if (!match.getTeam1().getId().equals(teamId) && !match.getTeam2().getId().equals(teamId)) {
            throw new IllegalArgumentException(fieldName + " must be one of the match teams");
        }

        return teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("Team not found"));
    }

    private Player validateMatchPlayer(Long matchId, Long playerId, String fieldName) {
        if (playerId == null) {
            return null;
        }

        if (!matchSquadRepository.existsByMatchIdAndPlayerId(matchId, playerId)) {
            throw new IllegalArgumentException(fieldName + " must belong to the match squad");
        }

        return playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found"));
    }

    private void syncMatchStatus(Match match, ResultStatus resultStatus) {
        if (resultStatus == ResultStatus.FINAL) {
            match.updateStatus(MatchStatus.COMPLETED);
            return;
        }

        if (resultStatus == ResultStatus.ABANDONED || resultStatus == ResultStatus.NO_RESULT) {
            match.updateStatus(MatchStatus.ABANDONED);
        }
    }

    MatchResultResponseDto toResponse(MatchResult matchResult) {
        Match match = matchResult.getMatch();
        MatchPlayerDto bestEconomyBowler = toPlayerSummary(matchResult.getBestEconomyBowlerPlayer());
        return new MatchResultResponseDto(
                matchResult.getId(),
                match.getId(),
                matchResult.getResultStatus().name(),
                toTeamSummary(matchResult.getActualWinnerTeam()),
                toTeamSummary(matchResult.getActualTossWinnerTeam()),
                toPlayerSummary(matchResult.getHighestRunScorerPlayer()),
                toPlayerSummary(matchResult.getHighestWicketTakerPlayer()),
                toPlayerSummary(matchResult.getMostSixesPlayer()),
                toPlayerSummary(matchResult.getMostFoursPlayer()),
                toPlayerSummary(matchResult.getMostCatchesPlayer()),
                toPlayerSummary(matchResult.getManOfMatchPlayer()),
                bestEconomyBowler,
                bestEconomyBowler,
                toPlayerSummary(matchResult.getBestStrikerPlayer()),
                matchResult.getActualTeam1Score(),
                matchResult.getActualTeam2Score(),
                new MatchResultMatchSummaryDto(
                        match.getId(),
                        match.getMatchNumber(),
                        match.getStatus().name(),
                        toTeamSummary(match.getTeam1()),
                        toTeamSummary(match.getTeam2()),
                        match.getMatchStartTime()
                ),
                matchResult.getCreatedAt(),
                matchResult.getUpdatedAt()
        );
    }

    private TeamSummaryDto toTeamSummary(Team team) {
        if (team == null) {
            return null;
        }
        return new TeamSummaryDto(team.getId(), team.getName(), team.getCode());
    }

    private MatchPlayerDto toPlayerSummary(Player player) {
        if (player == null) {
            return null;
        }
        return new MatchPlayerDto(player.getId(), player.getFullName(), player.getTeam().getId(), player.getTeam().getCode(), player.getRole() == null ? null : player.getRole().name());
    }
}
