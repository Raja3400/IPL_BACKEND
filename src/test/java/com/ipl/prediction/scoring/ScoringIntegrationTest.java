package com.ipl.prediction.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ScoringIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-03-20T10:00:00Z"), ZoneId.of("Asia/Kolkata"));
        }
    }

    @BeforeEach
    void resetMutableTables() {
        jdbcTemplate.update("DELETE FROM predictions");
        jdbcTemplate.update("DELETE FROM match_results");
        jdbcTemplate.update("DELETE FROM app_user");
        jdbcTemplate.update("UPDATE matches SET status = 'UPCOMING' WHERE id IN (1, 2, 3, 4, 5)");
        jdbcTemplate.update("UPDATE matches SET status = 'COMPLETED' WHERE id IN (6, 7)");
        jdbcTemplate.update("UPDATE matches SET status = 'LIVE' WHERE id = 8");
        jdbcTemplate.update("UPDATE matches SET status = 'ABANDONED' WHERE id = 9");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-20 17:00:00', timezone = 'Asia/Kolkata' WHERE id = 1");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-20 18:30:00', timezone = 'Asia/Kolkata' WHERE id = 2");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-21 18:00:00', timezone = 'Asia/Kolkata' WHERE id = 3");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-22 14:00:00', timezone = 'Asia/Kolkata' WHERE id = 4");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-22 18:00:00', timezone = 'Asia/Kolkata' WHERE id = 5");
    }

    @Test
    void scoringRunForFinalResultSucceeds() throws Exception {
        String token = authenticate("+919744444441");

        createPrediction(token, 1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176);
        createFinalResult(1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176);

        mockMvc.perform(post("/api/internal/scoring/run/1")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Scoring run completed"))
                .andExpect(jsonPath("$.data.matchId").value(1))
                .andExpect(jsonPath("$.data.processedPredictions").value(1))
                .andExpect(jsonPath("$.data.resultStatus").value("FINAL"));
    }

    @Test
    void scoringRunWithNoPredictionsSucceedsWithZeroProcessed() throws Exception {
        String token = authenticate("+919744444442");

        createFinalResult(2, 3, 4, 25, 45, 25, 25, 37, 25, 25, 25, 190, 181);

        mockMvc.perform(post("/api/internal/scoring/run/2")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.processedPredictions").value(0));
    }

    @Test
    void scoringRunWithMissingResultFails() throws Exception {
        authenticate("+919744444443");

        mockMvc.perform(post("/api/internal/scoring/run/3")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Match result not found"));
    }

    @Test
    void scoringRunForAbandonedResultStoresZeroPoints() throws Exception {
        String token = authenticate("+919744444444");

        createPrediction(token, 4, 7, 8, 73, 93, 90, 91, 78, 90, 88, 76, 184, 176);
        createStatusOnlyResult(4, "ABANDONED");

        mockMvc.perform(post("/api/internal/scoring/run/4")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resultStatus").value("ABANDONED"));

        mockMvc.perform(get("/api/predictions/4/score")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pointsAwarded").value(0))
                .andExpect(jsonPath("$.data.scoreBreakdown.status.resultStatus").value("ABANDONED"));
    }

    @Test
    void scoringRunForNoResultStoresZeroPoints() throws Exception {
        String token = authenticate("+919744444445");

        createPrediction(token, 5, 9, 10, 97, 116, 97, 99, 103, 97, 97, 112, 201, 188);
        createStatusOnlyResult(5, "NO_RESULT");

        mockMvc.perform(post("/api/internal/scoring/run/5")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resultStatus").value("NO_RESULT"));

        mockMvc.perform(get("/api/predictions/5/score")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pointsAwarded").value(0))
                .andExpect(jsonPath("$.data.scoreBreakdown.status.resultStatus").value("NO_RESULT"));
    }

    @Test
    void scoringRerunSafelyOverwritesValues() throws Exception {
        String token = authenticate("+919744444446");

        createPrediction(token, 1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176);
        createFinalResult(1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176);
        runScoring(1);

        mockMvc.perform(get("/api/predictions/1/score")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pointsAwarded").value(150));

        updateFinalResult(1, 2, 1, 13, 22, 16, 15, 18, 16, 16, 20, 170, 168);
        runScoring(1);

        mockMvc.perform(get("/api/predictions/1/score")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pointsAwarded").value(25))
                .andExpect(jsonPath("$.data.scoreBreakdown.winner.matched").value(false))
                .andExpect(jsonPath("$.data.scoreBreakdown.team1Score.points").value(10))
                .andExpect(jsonPath("$.data.scoreBreakdown.team2Score.points").value(15));
    }

    @Test
    void getPredictionScoreWorks() throws Exception {
        String token = authenticate("+919744444447");

        createPrediction(token, 1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176);
        createFinalResult(1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176);
        runScoring(1);

        mockMvc.perform(get("/api/predictions/1/score")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Prediction score fetched successfully"))
                .andExpect(jsonPath("$.data.matchId").value(1))
                .andExpect(jsonPath("$.data.pointsAwarded").value(150))
                .andExpect(jsonPath("$.data.scoreBreakdown.team1Score.points").value(25));
    }

    @Test
    void scoringRejectsPendingResults() throws Exception {
        authenticate("+919744444448");

        createStatusOnlyResult(3, "PENDING");

        mockMvc.perform(post("/api/internal/scoring/run/3")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cannot score predictions while resultStatus is PENDING"));
    }

    private void runScoring(long matchId) throws Exception {
        mockMvc.perform(post("/api/internal/scoring/run/" + matchId)
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk());
    }

    private void createPrediction(
            String token,
            long matchId,
            long winnerTeamId,
            long tossWinnerTeamId,
            long highestRunScorerPlayerId,
            long highestWicketTakerPlayerId,
            long mostSixesPlayerId,
            long mostFoursPlayerId,
            long mostCatchesPlayerId,
            long manOfMatchPlayerId,
            long longestSixPlayerId,
            long bestStrikerPlayerId,
            int predictedTeam1Score,
            int predictedTeam2Score
    ) throws Exception {
        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(predictionJson(matchId, winnerTeamId, tossWinnerTeamId, highestRunScorerPlayerId, highestWicketTakerPlayerId, mostSixesPlayerId, mostFoursPlayerId, mostCatchesPlayerId, manOfMatchPlayerId, longestSixPlayerId, bestStrikerPlayerId, predictedTeam1Score, predictedTeam2Score)))
                .andExpect(status().isOk());
    }

    private void createFinalResult(
            long matchId,
            long winnerTeamId,
            long tossWinnerTeamId,
            long highestRunScorerPlayerId,
            long highestWicketTakerPlayerId,
            long mostSixesPlayerId,
            long mostFoursPlayerId,
            long mostCatchesPlayerId,
            long manOfMatchPlayerId,
            long longestSixPlayerId,
            long bestStrikerPlayerId,
            int actualTeam1Score,
            int actualTeam2Score
    ) throws Exception {
        mockMvc.perform(post("/api/internal/match-results")
                        .header("Authorization", adminAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchResultJson(matchId, winnerTeamId, tossWinnerTeamId, highestRunScorerPlayerId, highestWicketTakerPlayerId, mostSixesPlayerId, mostFoursPlayerId, mostCatchesPlayerId, manOfMatchPlayerId, longestSixPlayerId, bestStrikerPlayerId, actualTeam1Score, actualTeam2Score, "FINAL")))
                .andExpect(status().isOk());
    }

    private void updateFinalResult(
            long matchId,
            long winnerTeamId,
            long tossWinnerTeamId,
            long highestRunScorerPlayerId,
            long highestWicketTakerPlayerId,
            long mostSixesPlayerId,
            long mostFoursPlayerId,
            long mostCatchesPlayerId,
            long manOfMatchPlayerId,
            long longestSixPlayerId,
            long bestStrikerPlayerId,
            int actualTeam1Score,
            int actualTeam2Score
    ) throws Exception {
        mockMvc.perform(put("/api/internal/match-results/" + matchId)
                        .header("Authorization", adminAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchResultJson(matchId, winnerTeamId, tossWinnerTeamId, highestRunScorerPlayerId, highestWicketTakerPlayerId, mostSixesPlayerId, mostFoursPlayerId, mostCatchesPlayerId, manOfMatchPlayerId, longestSixPlayerId, bestStrikerPlayerId, actualTeam1Score, actualTeam2Score, "FINAL")))
                .andExpect(status().isOk());
    }

    private void createStatusOnlyResult(long matchId, String resultStatus) throws Exception {
        mockMvc.perform(post("/api/internal/match-results")
                        .header("Authorization", adminAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("matchId", matchId, "resultStatus", resultStatus))))
                .andExpect(status().isOk());
    }

    private String adminAuthorization() {
        return "Basic " + Base64.getEncoder().encodeToString("admin:change-me".getBytes(StandardCharsets.UTF_8));
    }

    private String authenticate(String mobileNumber) throws Exception {
        String otpResponse = mockMvc.perform(post("/api/auth/request-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobileNumber", mobileNumber))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String otp = objectMapper.readTree(otpResponse).get("demoOtp").asText();
        String verifyResponse = mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobileNumber", mobileNumber, "otp", otp))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode responseJson = objectMapper.readTree(verifyResponse);
        return responseJson.get("accessToken").asText();
    }

    private String predictionJson(
            long matchId,
            long winnerTeamId,
            long tossWinnerTeamId,
            long highestRunScorerPlayerId,
            long highestWicketTakerPlayerId,
            long mostSixesPlayerId,
            long mostFoursPlayerId,
            long mostCatchesPlayerId,
            long manOfMatchPlayerId,
            long longestSixPlayerId,
            long bestStrikerPlayerId,
            int predictedTeam1Score,
            int predictedTeam2Score
    ) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("matchId", matchId);
        payload.put("predictedWinnerTeamId", winnerTeamId);
        payload.put("predictedTossWinnerTeamId", tossWinnerTeamId);
        payload.put("highestRunScorerPlayerId", highestRunScorerPlayerId);
        payload.put("highestWicketTakerPlayerId", highestWicketTakerPlayerId);
        payload.put("mostSixesPlayerId", mostSixesPlayerId);
        payload.put("mostFoursPlayerId", mostFoursPlayerId);
        payload.put("mostCatchesPlayerId", mostCatchesPlayerId);
        payload.put("manOfMatchPlayerId", manOfMatchPlayerId);
        payload.put("bestEconomyBowlerPlayerId", longestSixPlayerId);
        payload.put("longestSixPlayerId", longestSixPlayerId);
        payload.put("bestStrikerPlayerId", bestStrikerPlayerId);
        payload.put("predictedTeam1Score", predictedTeam1Score);
        payload.put("predictedTeam2Score", predictedTeam2Score);
        return objectMapper.writeValueAsString(payload);
    }

    private String matchResultJson(
            long matchId,
            long winnerTeamId,
            long tossWinnerTeamId,
            long highestRunScorerPlayerId,
            long highestWicketTakerPlayerId,
            long mostSixesPlayerId,
            long mostFoursPlayerId,
            long mostCatchesPlayerId,
            long manOfMatchPlayerId,
            long longestSixPlayerId,
            long bestStrikerPlayerId,
            int actualTeam1Score,
            int actualTeam2Score,
            String resultStatus
    ) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("matchId", matchId);
        payload.put("actualWinnerTeamId", winnerTeamId);
        payload.put("actualTossWinnerTeamId", tossWinnerTeamId);
        payload.put("highestRunScorerPlayerId", highestRunScorerPlayerId);
        payload.put("highestWicketTakerPlayerId", highestWicketTakerPlayerId);
        payload.put("mostSixesPlayerId", mostSixesPlayerId);
        payload.put("mostFoursPlayerId", mostFoursPlayerId);
        payload.put("mostCatchesPlayerId", mostCatchesPlayerId);
        payload.put("manOfMatchPlayerId", manOfMatchPlayerId);
        payload.put("bestEconomyBowlerPlayerId", longestSixPlayerId);
        payload.put("longestSixPlayerId", longestSixPlayerId);
        payload.put("bestStrikerPlayerId", bestStrikerPlayerId);
        payload.put("actualTeam1Score", actualTeam1Score);
        payload.put("actualTeam2Score", actualTeam2Score);
        payload.put("resultStatus", resultStatus);
        return objectMapper.writeValueAsString(payload);
    }
}


