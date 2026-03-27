package com.ipl.prediction.leaderboard;

import com.ipl.prediction.common.exception.NotFoundException;
import com.ipl.prediction.leaderboard.dto.CurrentUserMatchRankDto;
import com.ipl.prediction.leaderboard.dto.LeaderboardFiltersDto;
import com.ipl.prediction.leaderboard.dto.MatchLeaderboardItemDto;
import com.ipl.prediction.leaderboard.dto.MatchLeaderboardResponseDto;
import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.MatchRepository;
import com.ipl.prediction.match.MatchStatusResolver;
import com.ipl.prediction.matchresult.MatchResult;
import com.ipl.prediction.matchresult.MatchResultRepository;
import com.ipl.prediction.prediction.Prediction;
import com.ipl.prediction.prediction.PredictionRepository;
import com.ipl.prediction.scoring.dto.ScoreMatchSummaryDto;
import com.ipl.prediction.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class LeaderboardService {

    private final MatchRepository matchRepository;
    private final MatchResultRepository matchResultRepository;
    private final PredictionRepository predictionRepository;
    private final MatchStatusResolver matchStatusResolver;

    public LeaderboardService(
            MatchRepository matchRepository,
            MatchResultRepository matchResultRepository,
            PredictionRepository predictionRepository,
            MatchStatusResolver matchStatusResolver
    ) {
        this.matchRepository = matchRepository;
        this.matchResultRepository = matchResultRepository;
        this.predictionRepository = predictionRepository;
        this.matchStatusResolver = matchStatusResolver;
    }

    @Transactional(readOnly = true)
    public MatchLeaderboardResponseDto getMatchLeaderboard(
            Long matchId,
            Long currentUserId,
            String country,
            String state,
            String city,
            int page,
            int size
    ) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new NotFoundException("Match not found"));

        List<Prediction> predictions = predictionRepository.findAllByMatchIdOrderBySubmittedAtAsc(matchId);
        LeaderboardFiltersDto filtersApplied = new LeaderboardFiltersDto(country, state, city);
        ScoreMatchSummaryDto matchSummary = ScoreDetailMapper.toMatchSummary(match, matchStatusResolver.resolve(match));

        if (!predictions.isEmpty() && predictions.stream().noneMatch(prediction -> prediction.getScoredAt() != null)) {
            return new MatchLeaderboardResponseDto(
                    matchId,
                    matchSummary,
                    filtersApplied,
                    false,
                    "Leaderboard is not available until scoring is complete for this match.",
                    0,
                    page,
                    size,
                    List.of(),
                    null
            );
        }

        MatchResult matchResult = matchResultRepository.findByMatchId(matchId).orElse(null);

        List<RankedPrediction> rankedPredictions = predictions.stream()
                .filter(prediction -> prediction.getScoredAt() != null)
                .filter(prediction -> matchesFilter(prediction.getUser(), country, state, city))
                .map(prediction -> RankedPrediction.from(prediction, currentUserId, calculateCombinedScoreError(prediction, matchResult)))
                .sorted(Comparator
                        .comparing(RankedPrediction::pointsAwarded, Comparator.reverseOrder())
                        .thenComparing(RankedPrediction::sortScoreError)
                        .thenComparing(RankedPrediction::submittedAt)
                        .thenComparing(RankedPrediction::predictionId))
                .toList();

        List<MatchLeaderboardItemDto> rankedItems = assignRanks(rankedPredictions);
        long totalEntries = rankedItems.size();
        int fromIndex = Math.min(page * size, rankedItems.size());
        int toIndex = Math.min(fromIndex + size, rankedItems.size());
        List<MatchLeaderboardItemDto> pagedItems = rankedItems.subList(fromIndex, toIndex);

        CurrentUserMatchRankDto currentUserRank = rankedItems.stream()
                .filter(MatchLeaderboardItemDto::currentUser)
                .findFirst()
                .map(item -> new CurrentUserMatchRankDto(matchId, item.userId(), item.rank(), item.pointsAwarded(), item.combinedScoreError()))
                .orElse(null);

        return new MatchLeaderboardResponseDto(
                matchId,
                matchSummary,
                filtersApplied,
                true,
                rankedItems.isEmpty() ? "No scored predictions available for this match." : null,
                totalEntries,
                page,
                size,
                pagedItems,
                currentUserRank
        );
    }

    private List<MatchLeaderboardItemDto> assignRanks(List<RankedPrediction> rankedPredictions) {
        AtomicInteger rank = new AtomicInteger(1);
        return rankedPredictions.stream()
                .map(prediction -> new MatchLeaderboardItemDto(
                        rank.getAndIncrement(),
                        prediction.userId(),
                        prediction.userName(),
                        prediction.city(),
                        prediction.state(),
                        prediction.country(),
                        prediction.pointsAwarded(),
                        prediction.combinedScoreError(),
                        prediction.submittedAt(),
                        prediction.currentUser()
                ))
                .toList();
    }

    private Integer calculateCombinedScoreError(Prediction prediction, MatchResult matchResult) {
        if (matchResult == null || matchResult.getActualTeam1Score() == null || matchResult.getActualTeam2Score() == null) {
            return null;
        }

        return Math.abs(prediction.getPredictedTeam1Score() - matchResult.getActualTeam1Score())
                + Math.abs(prediction.getPredictedTeam2Score() - matchResult.getActualTeam2Score());
    }

    private boolean matchesFilter(User user, String country, String state, String city) {
        return matchesLocation(user.getCountry(), country)
                && matchesLocation(user.getState(), state)
                && matchesLocation(user.getCity(), city);
    }

    private boolean matchesLocation(String actual, String filter) {
        if (filter == null || filter.isBlank()) {
            return true;
        }
        if (actual == null) {
            return false;
        }
        return actual.trim().toLowerCase(Locale.ROOT).equals(filter.trim().toLowerCase(Locale.ROOT));
    }

    private record RankedPrediction(
            Long predictionId,
            Long userId,
            String userName,
            String city,
            String state,
            String country,
            Integer pointsAwarded,
            Integer combinedScoreError,
            Integer sortScoreError,
            Instant submittedAt,
            boolean currentUser
    ) {
        private static RankedPrediction from(Prediction prediction, Long currentUserId, Integer combinedScoreError) {
            User user = prediction.getUser();
            return new RankedPrediction(
                    prediction.getId(),
                    user.getId(),
                    Optional.ofNullable(user.getName()).filter(name -> !name.isBlank()).orElse(user.getMobileNumber()),
                    user.getCity(),
                    user.getState(),
                    user.getCountry(),
                    prediction.getPointsAwarded(),
                    combinedScoreError,
                    combinedScoreError != null ? combinedScoreError : Integer.MAX_VALUE,
                    prediction.getSubmittedAt(),
                    user.getId().equals(currentUserId)
            );
        }
    }
}
