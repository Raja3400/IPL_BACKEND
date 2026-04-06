package com.ipl.prediction.matchresult;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class MatchResultWorkflowIntegrationTest {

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
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-20 17:00:00' WHERE id = 1");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-20 14:00:00' WHERE id = 2");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-21 18:00:00' WHERE id = 3");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-22 14:00:00' WHERE id = 4");
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-22 18:00:00' WHERE id = 5");
    }

    @Test
    void savingFinalResultAutoTriggersScoring() throws Exception {
        String token = authenticate("+919700000001");
        createPrediction(token, 1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176);

        mockMvc.perform(post("/api/internal/match-results")
                        .header("Authorization", adminAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchResultJson(1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176, "FINAL")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Match result created successfully. Automatic scoring processed where applicable."));

        mockMvc.perform(get("/api/predictions/1/score")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pointsAwarded").value(150));
    }

    @Test
    void savingAbandonedResultAutoTriggersZeroPointScoring() throws Exception {
        String token = authenticate("+919700000002");
        createPrediction(token, 4, 7, 8, 73, 93, 90, 91, 78, 90, 88, 76, 184, 176);

        mockMvc.perform(post("/api/internal/match-results")
                        .header("Authorization", adminAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("matchId", 4, "resultStatus", "ABANDONED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resultStatus").value("ABANDONED"));

        mockMvc.perform(get("/api/predictions/4/score")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pointsAwarded").value(0))
                .andExpect(jsonPath("$.data.resultStatus").value("ABANDONED"));
    }

    @Test
    void invalidResultPayloadIsRejected() throws Exception {
        authenticate("+919700000003");

        mockMvc.perform(post("/api/internal/match-results")
                        .header("Authorization", adminAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "matchId", 1,
                                "actualWinnerTeamId", 9,
                                "resultStatus", "FINAL"
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminSupportEndpointsReturnData() throws Exception {
        String token = authenticate("+919700000004");
        createPrediction(token, 1, 1, 2, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176);

        mockMvc.perform(get("/api/internal/matches/pending-results")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[?(@.matchId == 2)]").exists());

        mockMvc.perform(get("/api/internal/dashboard/summary")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers").value(1))
                .andExpect(jsonPath("$.data.totalPredictions").value(1))
                .andExpect(jsonPath("$.data.matchesPendingResults").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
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


