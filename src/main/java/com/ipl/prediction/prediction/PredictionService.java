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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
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
    private final Clock clock;

    public PredictionService(
            PredictionRepository predictionRepository,
            UserRepository userRepository,
            MatchRepository matchRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            MatchSquadRepository matchSquadRepository,
            MatchStatusResolver matchStatusResolver,
            Clock clock
    ) {
        this.predictionRepository = predictionRepository;
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.matchSquadRepository = matchSquadRepository;
        this.matchStatusResolver = matchStatusResolver;
        this.clock = clock;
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
        Team predictedWinnerTeam = validateRequiredTeam(match, request.predictedWinnerTeamId(), "predictedWinnerTeamId");
        Team predictedTossWinnerTeam = resolvePredictedTossWinnerTeam(prediction, match, request.predictedTossWinnerTeamId());

        Player highestRunScorerPlayer = validateMatchPlayer(match.getId(), request.highestRunScorerPlayerId(), "highestRunScorerPlayerId");
        Player highestWicketTakerPlayer = validateMatchPlayer(match.getId(), request.highestWicketTakerPlayerId(), "highestWicketTakerPlayerId");
        Player mostSixesPlayer = validateMatchPlayer(match.getId(), request.mostSixesPlayerId(), "mostSixesPlayerId");
        Player mostFoursPlayer = validateMatchPlayer(match.getId(), request.mostFoursPlayerId(), "mostFoursPlayerId");
        Player mostCatchesPlayer = validateMatchPlayer(match.getId(), request.mostCatchesPlayerId(), "mostCatchesPlayerId");
        Player manOfMatchPlayer = validateMatchPlayer(match.getId(), request.manOfMatchPlayerId(), "manOfMatchPlayerId");
        Player bestEconomyBowlerPlayer = validateMatchPlayer(match.getId(), resolveBestEconomyBowlerPlayerId(request), "bestEconomyBowlerPlayerId");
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
                bestEconomyBowlerPlayer,
                bestStrikerPlayer,
                request.predictedTeam1Score(),
                request.predictedTeam2Score()
        );
    }

    private Team resolvePredictedTossWinnerTeam(Prediction prediction, Match match, Long requestedTeamId) {
        if (!isTossWinnerLocked(match)) {
            if (requestedTeamId == null) {
                throw new IllegalArgumentException("predictedTossWinnerTeamId is required before toss prediction lock time");
            }
            return validateRequiredTeam(match, requestedTeamId, "predictedTossWinnerTeamId");
        }

        Team existingSelection = prediction.getPredictedTossWinnerTeam();
        if (requestedTeamId == null) {
            return existingSelection;
        }

        if (existingSelection != null && existingSelection.getId().equals(requestedTeamId)) {
            return existingSelection;
        }

        throw new IllegalArgumentException("Toss winner prediction is locked 30 minutes before the scheduled start time.");
    }

    private Long resolveBestEconomyBowlerPlayerId(PredictionRequestDto request) {
        Long playerId = request.bestEconomyBowlerPlayerId() != null
                ? request.bestEconomyBowlerPlayerId()
                : request.longestSixPlayerId();
        if (playerId == null) {
            throw new IllegalArgumentException("bestEconomyBowlerPlayerId is required");
        }
        return playerId;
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

    private Team validateRequiredTeam(Match match, Long teamId, String fieldName) {
        Team team = validateOptionalTeam(match, teamId, fieldName);
        if (team == null) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return team;
    }

    private Team validateOptionalTeam(Match match, Long teamId, String fieldName) {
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
        if (!matchSquadRepository.existsByMatchIdAndPlayerId(matchId, playerId)) {
            throw new IllegalArgumentException(fieldName + " must belong to the match squad");
        }

        return playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found"));
    }

    private boolean shouldLock(Match match) {
        return matchStatusResolver.resolve(match) != MatchStatus.UPCOMING;
    }

    private boolean isTossWinnerLocked(Match match) {
        Instant tossLockInstant = match.getMatchStartTime()
                .atZone(ZoneId.of(match.getTimezone()))
                .minusMinutes(30)
                .toInstant();
        return !Instant.now(clock).isBefore(tossLockInstant);
    }

    private void syncLockState(Prediction prediction) {
        if (!prediction.isLocked() && shouldLock(prediction.getMatch())) {
            prediction.markLocked();
            predictionRepository.save(prediction);
        }
    }

    public PredictionResponseDto toResponse(Prediction prediction) {
        MatchPlayerDto bestEconomyBowler = toPlayerSummary(prediction.getBestEconomyBowlerPlayer());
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
                bestEconomyBowler,
                bestEconomyBowler,
                toPlayerSummary(prediction.getBestStrikerPlayer()),
                prediction.getPredictedTeam1Score(),
                prediction.getPredictedTeam2Score(),
                prediction.isLocked(),
                isTossWinnerLocked(prediction.getMatch()),
                prediction.getPointsAwarded(),
                prediction.getScoredAt(),
                prediction.getSubmittedAt(),
                prediction.getUpdatedAt()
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
