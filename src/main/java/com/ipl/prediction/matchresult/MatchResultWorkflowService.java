package com.ipl.prediction.matchresult;

import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.MatchRepository;
import com.ipl.prediction.match.MatchStatus;
import com.ipl.prediction.match.MatchStatusResolver;
import com.ipl.prediction.match.dto.TeamSummaryDto;
import com.ipl.prediction.matchresult.dto.AdminDashboardSummaryDto;
import com.ipl.prediction.matchresult.dto.MatchResultRequestDto;
import com.ipl.prediction.matchresult.dto.MatchResultResponseDto;
import com.ipl.prediction.matchresult.dto.PendingResultMatchDto;
import com.ipl.prediction.prediction.PredictionRepository;
import com.ipl.prediction.scoring.ScoringService;
import com.ipl.prediction.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

@Service
public class MatchResultWorkflowService {

    private static final Logger log = LoggerFactory.getLogger(MatchResultWorkflowService.class);

    private final MatchResultService matchResultService;
    private final ScoringService scoringService;
    private final MatchRepository matchRepository;
    private final MatchResultRepository matchResultRepository;
    private final UserRepository userRepository;
    private final PredictionRepository predictionRepository;
    private final Clock clock;
    private final MatchStatusResolver matchStatusResolver;

    public MatchResultWorkflowService(
            MatchResultService matchResultService,
            ScoringService scoringService,
            MatchRepository matchRepository,
            MatchResultRepository matchResultRepository,
            UserRepository userRepository,
            PredictionRepository predictionRepository,
            Clock clock,
            MatchStatusResolver matchStatusResolver
    ) {
        this.matchResultService = matchResultService;
        this.scoringService = scoringService;
        this.matchRepository = matchRepository;
        this.matchResultRepository = matchResultRepository;
        this.userRepository = userRepository;
        this.predictionRepository = predictionRepository;
        this.clock = clock;
        this.matchStatusResolver = matchStatusResolver;
    }

    public MatchResultResponseDto createMatchResult(MatchResultRequestDto request) {
        MatchResultResponseDto response = matchResultService.createMatchResult(request);
        autoScoreIfRequired(request.matchId(), request.resultStatus());
        return response;
    }

    public MatchResultResponseDto updateMatchResult(Long matchId, MatchResultRequestDto request) {
        MatchResultResponseDto response = matchResultService.updateMatchResult(matchId, request);
        autoScoreIfRequired(matchId, request.resultStatus());
        return response;
    }

    @Transactional(readOnly = true)
    public List<PendingResultMatchDto> getPendingResults() {
        return matchRepository.findAllByOrderByMatchStartTimeAscIdAsc()
                .stream()
                .filter(this::isEligibleForResultEntry)
                .map(match -> {
                    MatchResult matchResult = matchResultRepository.findByMatchId(match.getId()).orElse(null);
                    return new PendingResultMatchDto(
                            match.getId(),
                            match.getMatchNumber(),
                            match.getStage().name(),
                            matchStatusResolver.resolve(match).name(),
                            match.getMatchStartTime(),
                            new TeamSummaryDto(match.getTeam1().getId(), match.getTeam1().getName(), match.getTeam1().getCode()),
                            new TeamSummaryDto(match.getTeam2().getId(), match.getTeam2().getName(), match.getTeam2().getCode()),
                            match.getVenue().getName(),
                            match.getVenue().getCity(),
                            matchResult != null,
                            matchResult == null ? null : matchResult.getResultStatus().name()
                    );
                })
                .sorted(Comparator.comparing(PendingResultMatchDto::matchStartTime).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminDashboardSummaryDto getAdminDashboardSummary() {
        long matchesCompleted = matchRepository.findAll().stream().filter(match -> match.getStatus() == MatchStatus.COMPLETED).count();
        long matchesPendingResults = matchRepository.findAll().stream()
                .filter(this::isEligibleForResultEntry)
                .filter(match -> !matchResultRepository.existsByMatchId(match.getId()))
                .count();

        return new AdminDashboardSummaryDto(
                userRepository.count(),
                predictionRepository.count(),
                predictionRepository.findAll().stream().filter(prediction -> prediction.getScoredAt() != null).count(),
                matchesCompleted,
                matchesPendingResults
        );
    }

    private boolean isEligibleForResultEntry(Match match) {
        return matchResultRepository.existsByMatchId(match.getId())
                || matchStatusResolver.resolve(match) != MatchStatus.UPCOMING
                || hasMatchStarted(match);
    }

    private boolean hasMatchStarted(Match match) {
        ZoneId matchZone = ZoneId.of(match.getTimezone());
        LocalDateTime nowInMatchZone = LocalDateTime.ofInstant(clock.instant(), matchZone);
        return !match.getMatchStartTime().isAfter(nowInMatchZone);
    }

    private void autoScoreIfRequired(Long matchId, ResultStatus resultStatus) {
        if (resultStatus == ResultStatus.PENDING) {
            return;
        }

        try {
            scoringService.scoreMatch(matchId);
        } catch (RuntimeException exception) {
            log.error("Automatic scoring failed for match {} after result save", matchId, exception);
            throw new IllegalStateException("Result saved but automatic scoring failed. Please review the match result and retry scoring.");
        }
    }
}
