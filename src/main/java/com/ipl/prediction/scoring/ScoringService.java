package com.ipl.prediction.scoring;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ipl.prediction.common.exception.NotFoundException;
import com.ipl.prediction.leaderboard.ScoreDetailMapper;
import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.MatchRepository;
import com.ipl.prediction.match.MatchStatusResolver;
import com.ipl.prediction.matchresult.MatchResult;
import com.ipl.prediction.matchresult.MatchResultRepository;
import com.ipl.prediction.matchresult.ResultStatus;
import com.ipl.prediction.prediction.Prediction;
import com.ipl.prediction.prediction.PredictionRepository;
import com.ipl.prediction.scoring.dto.PredictionScoreResponseDto;
import com.ipl.prediction.scoring.dto.ScoringRunResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ScoringService {

    private final MatchRepository matchRepository;
    private final MatchResultRepository matchResultRepository;
    private final PredictionRepository predictionRepository;
    private final ObjectMapper objectMapper;
    private final MatchStatusResolver matchStatusResolver;

    public ScoringService(
            MatchRepository matchRepository,
            MatchResultRepository matchResultRepository,
            PredictionRepository predictionRepository,
            ObjectMapper objectMapper,
            MatchStatusResolver matchStatusResolver
    ) {
        this.matchRepository = matchRepository;
        this.matchResultRepository = matchResultRepository;
        this.predictionRepository = predictionRepository;
        this.objectMapper = objectMapper;
        this.matchStatusResolver = matchStatusResolver;
    }

    @Transactional
    public ScoringRunResponseDto scoreMatch(Long matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new NotFoundException("Match not found"));

        MatchResult matchResult = matchResultRepository.findByMatchId(matchId)
                .orElseThrow(() -> new NotFoundException("Match result not found"));

        if (matchResult.getResultStatus() == ResultStatus.PENDING) {
            throw new IllegalArgumentException("Cannot score predictions while resultStatus is PENDING");
        }

        if (matchResult.getResultStatus() == ResultStatus.FINAL) {
            validateFinalResultCompleteness(matchResult);
        }

        List<Prediction> predictions = predictionRepository.findAllByMatchIdOrderBySubmittedAtAsc(matchId);
        if (predictions.isEmpty()) {
            return new ScoringRunResponseDto(matchId, 0, 0, matchResult.getResultStatus().name(), "Scoring completed. No predictions found for this match.");
        }

        Instant scoredAt = Instant.now();
        for (Prediction prediction : predictions) {
            ScoredPrediction scoredPrediction = scorePrediction(prediction, matchResult);
            prediction.applyScoring(scoredPrediction.pointsAwarded(), scoredPrediction.breakdownJson(), scoredAt);
        }

        predictionRepository.saveAll(predictions);
        return new ScoringRunResponseDto(match.getId(), predictions.size(), 0, matchResult.getResultStatus().name(), "Scoring completed successfully");
    }

    @Transactional(readOnly = true)
    public PredictionScoreResponseDto getPredictionScore(Long userId, Long matchId) {
        Prediction prediction = predictionRepository.findByUserIdAndMatchId(userId, matchId)
                .orElseThrow(() -> new NotFoundException("Prediction not found"));

        MatchResult matchResult = matchResultRepository.findByMatchId(matchId)
                .orElseThrow(() -> new NotFoundException("Match result not found"));

        return new PredictionScoreResponseDto(
                prediction.getId(),
                prediction.getMatch().getId(),
                prediction.getPointsAwarded(),
                prediction.getPointsAwarded(),
                parseBreakdown(prediction.getScoreBreakdownJson()),
                prediction.getScoredAt(),
                matchResult.getResultStatus().name(),
                ScoreDetailMapper.toMatchSummary(prediction.getMatch(), matchStatusResolver.resolve(prediction.getMatch())),
                ScoreDetailMapper.toPredictionDetail(prediction),
                ScoreDetailMapper.toActualResultDetail(matchResult)
        );
    }

    public int calculateExactMatchPoints(Object predicted, Object actual, int configuredPoints) {
        if (predicted == null || actual == null) {
            return 0;
        }
        return predicted.equals(actual) ? configuredPoints : 0;
    }

    public int calculateScoreClosenessPoints(int predicted, int actual) {
        int difference = Math.abs(predicted - actual);
        if (difference == 0) {
            return ScoringConstants.SCORE_EXACT_POINTS;
        }
        if (difference <= 5) {
            return ScoringConstants.SCORE_WITHIN_5_POINTS;
        }
        if (difference <= 10) {
            return ScoringConstants.SCORE_WITHIN_10_POINTS;
        }
        if (difference <= 20) {
            return ScoringConstants.SCORE_WITHIN_20_POINTS;
        }
        if (difference <= 30) {
            return ScoringConstants.SCORE_WITHIN_30_POINTS;
        }
        return 0;
    }

    public ScoredPrediction scorePrediction(Prediction prediction, MatchResult matchResult) {
        Map<String, Object> breakdown = new LinkedHashMap<>();

        if (matchResult.getResultStatus() == ResultStatus.ABANDONED || matchResult.getResultStatus() == ResultStatus.NO_RESULT) {
            Map<String, Object> status = new LinkedHashMap<>();
            status.put("resultStatus", matchResult.getResultStatus().name());
            status.put("points", 0);
            status.put("reason", matchResult.getResultStatus() == ResultStatus.ABANDONED ? "Match abandoned" : "Match had no result");
            breakdown.put("status", status);
            return new ScoredPrediction(0, toJson(breakdown));
        }

        int totalPoints = 0;
        totalPoints += exactField(breakdown, "winner", prediction.getPredictedWinnerTeam().getId(), matchResult.getActualWinnerTeam().getId(), ScoringConstants.WINNER_POINTS);
        totalPoints += exactField(breakdown, "tossWinner", prediction.getPredictedTossWinnerTeam() == null ? null : prediction.getPredictedTossWinnerTeam().getId(), matchResult.getActualTossWinnerTeam().getId(), ScoringConstants.TOSS_WINNER_POINTS);
        totalPoints += exactField(breakdown, "highestRunScorer", prediction.getHighestRunScorerPlayer().getId(), matchResult.getHighestRunScorerPlayer().getId(), ScoringConstants.HIGHEST_RUN_SCORER_POINTS);
        totalPoints += exactField(breakdown, "highestWicketTaker", prediction.getHighestWicketTakerPlayer().getId(), matchResult.getHighestWicketTakerPlayer().getId(), ScoringConstants.HIGHEST_WICKET_TAKER_POINTS);
        totalPoints += exactField(breakdown, "mostSixes", prediction.getMostSixesPlayer().getId(), matchResult.getMostSixesPlayer().getId(), ScoringConstants.MOST_SIXES_POINTS);
        totalPoints += exactField(breakdown, "mostFours", prediction.getMostFoursPlayer().getId(), matchResult.getMostFoursPlayer().getId(), ScoringConstants.MOST_FOURS_POINTS);
        totalPoints += exactField(breakdown, "mostCatches", prediction.getMostCatchesPlayer().getId(), matchResult.getMostCatchesPlayer().getId(), ScoringConstants.MOST_CATCHES_POINTS);
        totalPoints += exactField(breakdown, "manOfTheMatch", prediction.getManOfMatchPlayer().getId(), matchResult.getManOfMatchPlayer().getId(), ScoringConstants.MAN_OF_THE_MATCH_POINTS);
        totalPoints += exactField(breakdown, "bestEconomyBowler", prediction.getBestEconomyBowlerPlayer().getId(), matchResult.getBestEconomyBowlerPlayer().getId(), ScoringConstants.BEST_ECONOMY_BOWLER_POINTS);
        totalPoints += exactField(breakdown, "bestStriker", prediction.getBestStrikerPlayer().getId(), matchResult.getBestStrikerPlayer().getId(), ScoringConstants.BEST_STRIKER_POINTS);
        totalPoints += scoreField(breakdown, "team1Score", prediction.getPredictedTeam1Score(), matchResult.getActualTeam1Score());
        totalPoints += scoreField(breakdown, "team2Score", prediction.getPredictedTeam2Score(), matchResult.getActualTeam2Score());

        return new ScoredPrediction(totalPoints, toJson(breakdown));
    }

    private void validateFinalResultCompleteness(MatchResult matchResult) {
        if (matchResult.getActualWinnerTeam() == null
                || matchResult.getActualTossWinnerTeam() == null
                || matchResult.getHighestRunScorerPlayer() == null
                || matchResult.getHighestWicketTakerPlayer() == null
                || matchResult.getMostSixesPlayer() == null
                || matchResult.getMostFoursPlayer() == null
                || matchResult.getMostCatchesPlayer() == null
                || matchResult.getManOfMatchPlayer() == null
                || matchResult.getBestEconomyBowlerPlayer() == null
                || matchResult.getBestStrikerPlayer() == null
                || matchResult.getActualTeam1Score() == null
                || matchResult.getActualTeam2Score() == null) {
            throw new IllegalArgumentException("Cannot score FINAL result because the match result is incomplete");
        }
    }

    private int exactField(Map<String, Object> breakdown, String key, Long predicted, Long actual, int configuredPoints) {
        int awarded = calculateExactMatchPoints(predicted, actual, configuredPoints);
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("predicted", predicted);
        entry.put("actual", actual);
        entry.put("matched", awarded > 0);
        entry.put("points", awarded);
        breakdown.put(key, entry);
        return awarded;
    }

    private int scoreField(Map<String, Object> breakdown, String key, Integer predicted, Integer actual) {
        int awarded = calculateScoreClosenessPoints(predicted, actual);
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("predicted", predicted);
        entry.put("actual", actual);
        entry.put("difference", Math.abs(predicted - actual));
        entry.put("points", awarded);
        breakdown.put(key, entry);
        return awarded;
    }

    private String toJson(Map<String, Object> breakdown) {
        try {
            return objectMapper.writeValueAsString(breakdown);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize score breakdown", exception);
        }
    }

    private JsonNode parseBreakdown(String scoreBreakdownJson) {
        if (scoreBreakdownJson == null || scoreBreakdownJson.isBlank()) {
            return objectMapper.nullNode();
        }
        try {
            JsonNode parsed = objectMapper.readTree(scoreBreakdownJson);
            if (parsed instanceof ObjectNode objectNode && objectNode.get("bestEconomyBowler") == null && objectNode.get("longestSix") != null) {
                objectNode.set("bestEconomyBowler", objectNode.get("longestSix"));
            }
            return parsed;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to parse score breakdown", exception);
        }
    }

    public record ScoredPrediction(int pointsAwarded, String breakdownJson) {
    }
}
