package com.ipl.prediction.leaderboard;

import com.ipl.prediction.leaderboard.dto.CurrentUserTournamentSummaryDto;
import com.ipl.prediction.leaderboard.dto.LeaderboardFiltersDto;
import com.ipl.prediction.leaderboard.dto.TournamentLeaderboardItemDto;
import com.ipl.prediction.leaderboard.dto.TournamentLeaderboardResponseDto;
import com.ipl.prediction.matchresult.MatchResult;
import com.ipl.prediction.matchresult.MatchResultRepository;
import com.ipl.prediction.prediction.Prediction;
import com.ipl.prediction.prediction.PredictionRepository;
import com.ipl.prediction.user.User;
import com.ipl.prediction.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TournamentLeaderboardService {

    private final PredictionRepository predictionRepository;
    private final MatchResultRepository matchResultRepository;
    private final UserRepository userRepository;

    public TournamentLeaderboardService(
            PredictionRepository predictionRepository,
            MatchResultRepository matchResultRepository,
            UserRepository userRepository
    ) {
        this.predictionRepository = predictionRepository;
        this.matchResultRepository = matchResultRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public TournamentLeaderboardResponseDto getTournamentLeaderboard(
            Long currentUserId,
            String country,
            String state,
            String city,
            int page,
            int size
    ) {
        LeaderboardFiltersDto filtersApplied = new LeaderboardFiltersDto(country, state, city);
        Map<Long, MatchResult> resultByMatchId = matchResultRepository.findAll().stream()
                .collect(Collectors.toMap(matchResult -> matchResult.getMatch().getId(), Function.identity()));

        List<Prediction> filteredPredictions = predictionRepository.findAll().stream()
                .filter(prediction -> matchesFilter(prediction.getUser(), country, state, city))
                .toList();

        Map<Long, AggregateStats> aggregateByUserId = filteredPredictions.stream()
                .collect(Collectors.groupingBy(prediction -> prediction.getUser().getId(), Collectors.collectingAndThen(Collectors.toList(), predictions -> AggregateStats.from(predictions, resultByMatchId, currentUserId))));

        List<AggregateStats> rankedAggregates = aggregateByUserId.values().stream()
                .filter(AggregateStats::hasScoredPredictions)
                .sorted(Comparator
                        .comparing(AggregateStats::totalPoints, Comparator.reverseOrder())
                        .thenComparing(AggregateStats::totalCombinedScoreError)
                        .thenComparing(AggregateStats::firstPredictionSubmittedAt)
                        .thenComparing(AggregateStats::userId))
                .toList();

        List<TournamentLeaderboardItemDto> rankedItems = assignRanks(rankedAggregates);
        long totalEntries = rankedItems.size();
        int fromIndex = Math.min(page * size, rankedItems.size());
        int toIndex = Math.min(fromIndex + size, rankedItems.size());
        List<TournamentLeaderboardItemDto> pagedItems = rankedItems.subList(fromIndex, toIndex);

        CurrentUserTournamentSummaryDto currentUserSummary = buildCurrentUserSummary(currentUserId, rankedItems, aggregateByUserId, country, state, city);
        String message = rankedItems.isEmpty() ? "Tournament leaderboard is not available until scored predictions exist." : null;

        return new TournamentLeaderboardResponseDto(filtersApplied, totalEntries, page, size, pagedItems, currentUserSummary, message);
    }

    private CurrentUserTournamentSummaryDto buildCurrentUserSummary(
            Long currentUserId,
            List<TournamentLeaderboardItemDto> rankedItems,
            Map<Long, AggregateStats> aggregateByUserId,
            String country,
            String state,
            String city
    ) {
        TournamentLeaderboardItemDto rankedItem = rankedItems.stream()
                .filter(TournamentLeaderboardItemDto::currentUser)
                .findFirst()
                .orElse(null);
        if (rankedItem != null) {
            return new CurrentUserTournamentSummaryDto(
                    rankedItem.userId(),
                    rankedItem.userName(),
                    rankedItem.rank(),
                    rankedItem.totalPoints(),
                    rankedItem.matchesPredicted(),
                    rankedItem.matchesScored(),
                    rankedItem.totalCombinedScoreError()
            );
        }

        AggregateStats aggregate = aggregateByUserId.get(currentUserId);
        if (aggregate != null) {
            return new CurrentUserTournamentSummaryDto(
                    aggregate.userId(),
                    aggregate.userName(),
                    null,
                    aggregate.hasScoredPredictions() ? aggregate.totalPoints() : 0,
                    aggregate.matchesPredicted(),
                    aggregate.matchesScored(),
                    aggregate.hasScoredPredictions() ? aggregate.totalCombinedScoreError() : 0
            );
        }

        return userRepository.findById(currentUserId)
                .map(user -> new CurrentUserTournamentSummaryDto(
                        user.getId(),
                        displayName(user),
                        null,
                        0,
                        0,
                        0,
                        0
                ))
                .orElse(null);
    }

    private List<TournamentLeaderboardItemDto> assignRanks(List<AggregateStats> rankedAggregates) {
        AtomicInteger rank = new AtomicInteger(1);
        return rankedAggregates.stream()
                .map(aggregate -> new TournamentLeaderboardItemDto(
                        rank.getAndIncrement(),
                        aggregate.userId(),
                        aggregate.userName(),
                        aggregate.city(),
                        aggregate.state(),
                        aggregate.country(),
                        aggregate.totalPoints(),
                        aggregate.matchesPredicted(),
                        aggregate.matchesScored(),
                        aggregate.totalCombinedScoreError(),
                        aggregate.currentUser()
                ))
                .toList();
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

    private String displayName(User user) {
        return Optional.ofNullable(user.getName()).filter(name -> !name.isBlank()).orElse(user.getMobileNumber());
    }

    private int calculateCombinedScoreError(Prediction prediction, MatchResult matchResult) {
        if (matchResult == null || matchResult.getActualTeam1Score() == null || matchResult.getActualTeam2Score() == null) {
            return 0;
        }

        return Math.abs(prediction.getPredictedTeam1Score() - matchResult.getActualTeam1Score())
                + Math.abs(prediction.getPredictedTeam2Score() - matchResult.getActualTeam2Score());
    }

    private record AggregateStats(
            Long userId,
            String userName,
            String city,
            String state,
            String country,
            Integer totalPoints,
            long matchesPredicted,
            long matchesScored,
            Integer totalCombinedScoreError,
            Instant firstPredictionSubmittedAt,
            boolean currentUser
    ) {
        private static AggregateStats from(List<Prediction> predictions, Map<Long, MatchResult> resultByMatchId, Long currentUserId) {
            User user = predictions.get(0).getUser();
            List<Prediction> scoredPredictions = predictions.stream()
                    .filter(prediction -> prediction.getScoredAt() != null)
                    .toList();

            int totalPoints = scoredPredictions.stream()
                    .map(Prediction::getPointsAwarded)
                    .filter(java.util.Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .sum();

            int totalCombinedScoreError = scoredPredictions.stream()
                    .mapToInt(prediction -> {
                        MatchResult matchResult = resultByMatchId.get(prediction.getMatch().getId());
                        return calculateCombinedScoreErrorStatic(prediction, matchResult);
                    })
                    .sum();

            Instant firstPredictionSubmittedAt = predictions.stream()
                    .map(Prediction::getSubmittedAt)
                    .min(Instant::compareTo)
                    .orElse(Instant.EPOCH);

            return new AggregateStats(
                    user.getId(),
                    Optional.ofNullable(user.getName()).filter(name -> !name.isBlank()).orElse(user.getMobileNumber()),
                    user.getCity(),
                    user.getState(),
                    user.getCountry(),
                    totalPoints,
                    predictions.size(),
                    scoredPredictions.size(),
                    totalCombinedScoreError,
                    firstPredictionSubmittedAt,
                    user.getId().equals(currentUserId)
            );
        }

        private static int calculateCombinedScoreErrorStatic(Prediction prediction, MatchResult matchResult) {
            if (matchResult == null || matchResult.getActualTeam1Score() == null || matchResult.getActualTeam2Score() == null) {
                return 0;
            }
            return Math.abs(prediction.getPredictedTeam1Score() - matchResult.getActualTeam1Score())
                    + Math.abs(prediction.getPredictedTeam2Score() - matchResult.getActualTeam2Score());
        }

        private boolean hasScoredPredictions() {
            return matchesScored > 0;
        }
    }
}

