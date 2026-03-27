package com.ipl.prediction.scoring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ipl.prediction.match.MatchStatusResolver;
import org.junit.jupiter.api.Test;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScoringServiceTest {

    private final ScoringService scoringService = new ScoringService(null, null, null, new ObjectMapper(), new MatchStatusResolver(Clock.systemUTC()));

    @Test
    void exactMatchReturnsConfiguredPoints() {
        assertEquals(10, scoringService.calculateExactMatchPoints(1L, 1L, 10));
    }

    @Test
    void exactMismatchReturnsZero() {
        assertEquals(0, scoringService.calculateExactMatchPoints(1L, 2L, 10));
    }

    @Test
    void closenessExactReturnsTwentyFive() {
        assertEquals(25, scoringService.calculateScoreClosenessPoints(180, 180));
    }

    @Test
    void closenessWithinFiveReturnsTwenty() {
        assertEquals(20, scoringService.calculateScoreClosenessPoints(180, 184));
    }

    @Test
    void closenessWithinTenReturnsFifteen() {
        assertEquals(15, scoringService.calculateScoreClosenessPoints(180, 189));
    }

    @Test
    void closenessWithinTwentyReturnsTen() {
        assertEquals(10, scoringService.calculateScoreClosenessPoints(180, 198));
    }

    @Test
    void closenessWithinThirtyReturnsFive() {
        assertEquals(5, scoringService.calculateScoreClosenessPoints(180, 208));
    }

    @Test
    void closenessAboveThirtyReturnsZero() {
        assertEquals(0, scoringService.calculateScoreClosenessPoints(180, 211));
    }
}
