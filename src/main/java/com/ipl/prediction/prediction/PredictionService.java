package com.ipl.prediction.prediction;

import com.ipl.prediction.common.exception.NotFoundException;
import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.MatchRepository;
import com.ipl.prediction.match.MatchSquadRepository;
import com.ipl.prediction.match.MatchStatus;
import com.ipl.prediction.match.MatchStatusResolver;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.PlayerRepository;
import com.ipl.prediction.match.Team;
import com.ipl.prediction.match.TeamRepository;
import com.ipl.prediction.match.dto.MatchPlayerDto;
import com.ipl.prediction.match.dto.TeamSummaryDto;
import com.ipl.prediction.prediction.dto.PredictionRequestDto;
import com.ipl.prediction.prediction.dto.PredictionResponseDto;
import com.ipl.prediction.user.User;
import com.ipl.prediction.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final UserRepository userRepository;
    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final MatchSquadRepository matchSquadRepository;
    private final MatchStatusResolver matchStatusResolver;

    public PredictionService(
            PredictionRepository predictionRepository,
            UserRepository userRepository,
            MatchRepository matchRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            MatchSquadRepository matchSquadRepository,
            MatchStatusResolver matchStatusResolver
    ) {
        this.predictionRepository = predictionRepository;
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.matchSquadRepository = matchSquadRepository;
        this.matchStatusResolver = matchStatusResolver;
    }

    @Transactional
    public PredictionResponseDto createPrediction(Long userId, PredictionRequestDto request) {
        Match match = getMatch(request.matchId());
        validatePredictionWindow(match);
        if (predictionRepository.existsByUserIdAndMatchId(userId, request.matchId())) {
            throw new IllegalArgumentException("Prediction already exists for this match");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        Prediction prediction = new Prediction(user, match);
        applyPredictionSelections(prediction, match, request);
        return toResponse(predictionRepository.save(prediction));
    }

    @Transactional
    public PredictionResponseDto updatePrediction(Long userId, Long matchId, PredictionRequestDto request) {
        if (!matchId.equals(request.matchId())) {
            throw new IllegalArgumentException("matchId in path and payload must match");
        }

        Prediction prediction = predictionRepository.findByUserIdAndMatchId(userId, matchId)
                .orElseThrow(() -> new NotFoundException("Prediction not found"));

        Match match = prediction.getMatch();
        if (shouldLock(match)) {
            prediction.markLocked();
            predictionRepository.save(prediction);
            throw new IllegalArgumentException("Prediction closed for this match. Editing is allowed only before the scheduled start time.");
        }

        validatePredictionWindow(match);
        applyPredictionSelections(prediction, match, request);
        return toResponse(predictionRepository.save(prediction));
    }

    @Transactional
    public PredictionResponseDto getPredictionForMatch(Long userId, Long matchId) {
        Prediction prediction = predictionRepository.findByUserIdAndMatchId(userId, matchId)
                .orElseThrow(() -> new NotFoundException("Prediction not found"));
        syncLockState(prediction);
        return toResponse(prediction);
    }

    @Transactional
    public List<PredictionResponseDto> getMyPredictions(Long userId) {
        return predictionRepository.findAllByUserIdOrderBySubmittedAtDesc(userId)
                .stream()
                .peek(this::syncLockState)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Prediction getPredictionEntityForMatch(Long userId, Long matchId) {
        return predictionRepository.findByUserIdAndMatchId(userId, matchId)
                .orElseThrow(() -> new NotFoundException("Prediction not found"));
    }

    private void applyPredictionSelections(Prediction prediction, Match match, PredictionRequestDto request) {
        Team predictedWinnerTeam = validateTeam(match, request.predictedWinnerTeamId(), "predictedWinnerTeamId");
        Team predictedTossWinnerTeam = validateTeam(match, request.predictedTossWinnerTeamId(), "predictedTossWinnerTeamId");

        Player highestRunScorerPlayer = validateMatchPlayer(match.getId(), request.highestRunScorerPlayerId(), "highestRunScorerPlayerId");
        Player highestWicketTakerPlayer = validateMatchPlayer(match.getId(), request.highestWicketTakerPlayerId(), "highestWicketTakerPlayerId");
        Player mostSixesPlayer = validateMatchPlayer(match.getId(), request.mostSixesPlayerId(), "mostSixesPlayerId");
        Player mostFoursPlayer = validateMatchPlayer(match.getId(), request.mostFoursPlayerId(), "mostFoursPlayerId");
        Player mostCatchesPlayer = validateMatchPlayer(match.getId(), request.mostCatchesPlayerId(), "mostCatchesPlayerId");
        Player manOfMatchPlayer = validateMatchPlayer(match.getId(), request.manOfMatchPlayerId(), "manOfMatchPlayerId");
        Player longestSixPlayer = validateMatchPlayer(match.getId(), request.longestSixPlayerId(), "longestSixPlayerId");
        Player bestStrikerPlayer = validateMatchPlayer(match.getId(), request.bestStrikerPlayerId(), "bestStrikerPlayerId");

        prediction.applySelections(
                predictedWinnerTeam,
                predictedTossWinnerTeam,
                highestRunScorerPlayer,
                highestWicketTakerPlayer,
                mostSixesPlayer,
                mostFoursPlayer,
                mostCatchesPlayer,
                manOfMatchPlayer,
                longestSixPlayer,
                bestStrikerPlayer,
                request.predictedTeam1Score(),
                request.predictedTeam2Score()
        );
    }

    private Match getMatch(Long matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new NotFoundException("Match not found"));
    }

    private void validatePredictionWindow(Match match) {
        if (matchStatusResolver.resolve(match) != MatchStatus.UPCOMING) {
            throw new IllegalArgumentException("Prediction closed for this match. Editing is allowed only before the scheduled start time.");
        }
    }

    private Team validateTeam(Match match, Long teamId, String fieldName) {
        if (!match.getTeam1().getId().equals(teamId) && !match.getTeam2().getId().equals(teamId)) {
            throw new IllegalArgumentException(fieldName + " must be one of the match teams");
        }

        return teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("Team not found"));
    }

    private Player validateMatchPlayer(Long matchId, Long playerId, String fieldName) {
        if (!matchSquadRepository.existsByMatchIdAndPlayerId(matchId, playerId)) {
            throw new IllegalArgumentException(fieldName + " must belong to the match squad");
        }

        return playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found"));
    }

    private boolean shouldLock(Match match) {
        return matchStatusResolver.resolve(match) != MatchStatus.UPCOMING;
    }

    private void syncLockState(Prediction prediction) {
        if (!prediction.isLocked() && shouldLock(prediction.getMatch())) {
            prediction.markLocked();
            predictionRepository.save(prediction);
        }
    }

    public PredictionResponseDto toResponse(Prediction prediction) {
        return new PredictionResponseDto(
                prediction.getId(),
                prediction.getMatch().getId(),
                prediction.getMatch().getMatchNumber(),
                matchStatusResolver.resolve(prediction.getMatch()).name(),
                prediction.getMatch().getMatchStartTime(),
                toTeamSummary(prediction.getMatch().getTeam1()),
                toTeamSummary(prediction.getMatch().getTeam2()),
                toTeamSummary(prediction.getPredictedWinnerTeam()),
                toTeamSummary(prediction.getPredictedTossWinnerTeam()),
                toPlayerSummary(prediction.getHighestRunScorerPlayer()),
                toPlayerSummary(prediction.getHighestWicketTakerPlayer()),
                toPlayerSummary(prediction.getMostSixesPlayer()),
                toPlayerSummary(prediction.getMostFoursPlayer()),
                toPlayerSummary(prediction.getMostCatchesPlayer()),
                toPlayerSummary(prediction.getManOfMatchPlayer()),
                toPlayerSummary(prediction.getLongestSixPlayer()),
                toPlayerSummary(prediction.getBestStrikerPlayer()),
                prediction.getPredictedTeam1Score(),
                prediction.getPredictedTeam2Score(),
                prediction.isLocked(),
                prediction.getPointsAwarded(),
                prediction.getScoredAt(),
                prediction.getSubmittedAt(),
                prediction.getUpdatedAt()
        );
    }

    private TeamSummaryDto toTeamSummary(Team team) {
        return new TeamSummaryDto(team.getId(), team.getName(), team.getCode());
    }

    private MatchPlayerDto toPlayerSummary(Player player) {
        return new MatchPlayerDto(player.getId(), player.getFullName(), player.getTeam().getId(), player.getTeam().getCode(), player.getRole() == null ? null : player.getRole().name());
    }
}
