package com.ipl.prediction.prediction;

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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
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
class PredictionIntegrationTest {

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
    void createsPredictionSuccessfully() throws Exception {
        AuthSession session = authenticate("+919700000001");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, 2L, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Prediction created successfully"))
                .andExpect(jsonPath("$.data.matchId").value(1))
                .andExpect(jsonPath("$.data.predictedWinnerTeam.code").value("MI"))
                .andExpect(jsonPath("$.data.predictedTeam1Score").value(182))
                .andExpect(jsonPath("$.data.isLocked").value(false));
    }

    @Test
    void allowsCreatingPredictionAfterTossLockWithoutTossWinner() throws Exception {
        jdbcTemplate.update("UPDATE matches SET match_start_time = TIMESTAMP '2026-03-20 15:45:00', timezone = 'Asia/Kolkata', status = 'UPCOMING' WHERE id = 1");
        AuthSession session = authenticate("+919700000010");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, null, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isTossWinnerLocked").value(true))
                .andExpect(jsonPath("$.data.predictedTossWinnerTeam").isEmpty());
    }

    @Test
    void updatesPredictionSuccessfullyBeforeMatchStart() throws Exception {
        AuthSession session = authenticate("+919700000002");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, 2L, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/predictions/1")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 2, 1L, 13, 9, 18, 20, 17, 16, 19, 5, 190, 181)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Prediction updated successfully"))
                .andExpect(jsonPath("$.data.predictedWinnerTeam.code").value("CSK"))
                .andExpect(jsonPath("$.data.predictedTossWinnerTeam.code").value("MI"))
                .andExpect(jsonPath("$.data.predictedTeam1Score").value(190));
    }

    @Test
    void rejectsUpdateAfterMatchStart() throws Exception {
        AuthSession session = authenticate("+919700000003");
        insertCompletedMatchPrediction(session.userId());

        mockMvc.perform(put("/api/predictions/6")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(6, 1, 3L, 1, 33, 5, 25, 27, 28, 29, 30, 180, 175)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Prediction closed for this match. Editing is allowed only before the scheduled start time."));
    }

    @Test
    void rejectsInvalidTeamSelection() throws Exception {
        AuthSession session = authenticate("+919700000004");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 10, 2L, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("predictedWinnerTeamId must be one of the match teams"));
    }

    @Test
    void rejectsInvalidPlayerSelectionOutsideMatchSquad() throws Exception {
        AuthSession session = authenticate("+919700000005");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, 2L, 25, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("highestRunScorerPlayerId must belong to the match squad"));
    }

    @Test
    void rejectsDuplicatePredictionForSameUserAndMatch() throws Exception {
        AuthSession session = authenticate("+919700000006");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, 2L, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, 2L, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Prediction already exists for this match"));
    }

    @Test
    void fetchesPredictionForMatch() throws Exception {
        AuthSession session = authenticate("+919700000007");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, 2L, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/predictions/1")
                        .header("Authorization", "Bearer " + session.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Prediction fetched successfully"))
                .andExpect(jsonPath("$.data.matchNumber").value(1))
                .andExpect(jsonPath("$.data.highestRunScorerPlayer.fullName").value("Rohit Sharma"));
    }

    @Test
    void fetchesAllPredictionsForCurrentUser() throws Exception {
        AuthSession session = authenticate("+919700000008");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, 2L, 1, 21, 5, 6, 17, 18, 3, 4, 182, 176)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(3, 5, 6L, 50, 69, 51, 54, 67, 63, 62, 65, 201, 189)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/predictions/me")
                        .header("Authorization", "Bearer " + session.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Predictions fetched successfully"))
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void rejectsInvalidScoreRange() throws Exception {
        AuthSession session = authenticate("+919700000009");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + session.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPredictionJson(1, 1, 2L, 1, 21, 5, 6, 17, 18, 3, 4, 301, 176)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    private AuthSession authenticate(String mobileNumber) throws Exception {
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
        return new AuthSession(responseJson.get("accessToken").asText(), responseJson.get("userId").asLong());
    }

    private String validPredictionJson(
            long matchId,
            long predictedWinnerTeamId,
            Long predictedTossWinnerTeamId,
            long highestRunScorerPlayerId,
            long highestWicketTakerPlayerId,
            long mostSixesPlayerId,
            long mostFoursPlayerId,
            long mostCatchesPlayerId,
            long manOfMatchPlayerId,
            long bestEconomyBowlerPlayerId,
            long bestStrikerPlayerId,
            int predictedTeam1Score,
            int predictedTeam2Score
    ) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("matchId", matchId);
        payload.put("predictedWinnerTeamId", predictedWinnerTeamId);
        payload.put("predictedTossWinnerTeamId", predictedTossWinnerTeamId);
        payload.put("highestRunScorerPlayerId", highestRunScorerPlayerId);
        payload.put("highestWicketTakerPlayerId", highestWicketTakerPlayerId);
        payload.put("mostSixesPlayerId", mostSixesPlayerId);
        payload.put("mostFoursPlayerId", mostFoursPlayerId);
        payload.put("mostCatchesPlayerId", mostCatchesPlayerId);
        payload.put("manOfMatchPlayerId", manOfMatchPlayerId);
        payload.put("bestEconomyBowlerPlayerId", bestEconomyBowlerPlayerId);
        payload.put("longestSixPlayerId", bestEconomyBowlerPlayerId);
        payload.put("bestStrikerPlayerId", bestStrikerPlayerId);
        payload.put("predictedTeam1Score", predictedTeam1Score);
        payload.put("predictedTeam2Score", predictedTeam2Score);
        return objectMapper.writeValueAsString(payload);
    }

    private void insertCompletedMatchPrediction(Long userId) {
        jdbcTemplate.update(
                """
                INSERT INTO predictions (
                    user_id, match_id, predicted_winner_team_id, predicted_toss_winner_team_id,
                    highest_run_scorer_player_id, highest_wicket_taker_player_id, most_sixes_player_id,
                    most_fours_player_id, most_catches_player_id, man_of_match_player_id,
                    best_economy_bowler_player_id, longest_six_player_id, best_striker_player_id, predicted_team1_score,
                    predicted_team2_score, is_locked
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                userId, 6L, 1L, 3L, 1L, 33L, 5L, 25L, 27L, 28L, 29L, 29L, 30L, 180, 175, false
        );
    }

    private record AuthSession(String token, Long userId) {
    }
}
