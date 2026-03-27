package com.ipl.prediction.dataimport;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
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
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OfficialIplImportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanupImportedData() {
        jdbcTemplate.update("DELETE FROM predictions WHERE match_id >= 1001");
        jdbcTemplate.update("DELETE FROM match_results WHERE match_id >= 1001");
        jdbcTemplate.update("DELETE FROM match_squads WHERE match_id >= 1001");
        jdbcTemplate.update("DELETE FROM matches WHERE id >= 1001");
        jdbcTemplate.update("DELETE FROM players WHERE id >= 2001");
        jdbcTemplate.update("DELETE FROM venues WHERE id >= 3001");
        jdbcTemplate.update("DELETE FROM tournaments WHERE id = 2026");
    }

    @Test
    void fullImportIsIdempotentAndPowersExistingFlows() throws Exception {
        mockMvc.perform(post("/api/internal/import/ipl/full")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.teams.fetched").value(10))
                .andExpect(jsonPath("$.data.venues.fetched").value(13))
                .andExpect(jsonPath("$.data.players.fetched").value(173))
                .andExpect(jsonPath("$.data.matches.fetched").value(72))
                .andExpect(jsonPath("$.data.matchSquads.fetched").value(2493));

        mockMvc.perform(post("/api/internal/import/ipl/full")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.teams.inserted").value(0))
                .andExpect(jsonPath("$.data.venues.inserted").value(0))
                .andExpect(jsonPath("$.data.players.inserted").value(0))
                .andExpect(jsonPath("$.data.matches.inserted").value(0));

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(72));
        mockMvc.perform(get("/api/matches/{id}", 1001L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.players.length()").value(32));

        mockMvc.perform(get("/api/matches/{id}", 1021L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchNumber").value(21))
                .andExpect(jsonPath("$.data.team1.code").value("SRH"))
                .andExpect(jsonPath("$.data.team2.code").value("RR"))
                .andExpect(jsonPath("$.data.venue.city").value("Hyderabad"))
                .andExpect(jsonPath("$.data.players.length()").isNotEmpty());

        String alphaToken = authenticate("+919877770002");
        updateProfile(alphaToken, "Official Alpha", "Bengaluru", "Karnataka", "India");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + alphaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(predictionJson(1001L, 3L, 6L, 2816L, 2906L, 2816L, 2803L, 2907L, 2816L, 2815L, 2816L, 186, 179)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/internal/match-results")
                        .header("Authorization", adminAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchResultJson(1001L, 3L, 6L, 2816L, 2906L, 2816L, 2803L, 2907L, 2816L, 2815L, 2816L, 186, 179, "FINAL")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/internal/scoring/run/{matchId}", 1001L)
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.processedPredictions").value(1));

        mockMvc.perform(get("/api/predictions/{matchId}/score", 1001L)
                        .header("Authorization", "Bearer " + alphaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPoints").value(150))
                .andExpect(jsonPath("$.data.myPrediction.team1Score").value(186))
                .andExpect(jsonPath("$.data.actualResult.team2Score").value(179));

        mockMvc.perform(get("/api/leaderboards/matches/{matchId}", 1001L)
                        .header("Authorization", "Bearer " + alphaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEntries").value(1))
                .andExpect(jsonPath("$.data.items[0].currentUser").value(true));

        mockMvc.perform(get("/api/leaderboards/tournament")
                        .header("Authorization", "Bearer " + alphaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEntries").value(1))
                .andExpect(jsonPath("$.data.currentUserSummary.rank").value(1));
    }

    @Test
    void squadImportUpdatesExistingSquadAssignments() throws Exception {
        mockMvc.perform(post("/api/internal/import/ipl/full")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk());

        jdbcTemplate.update(
                "UPDATE match_squads SET team_id = ?, player_id = ? WHERE id = ?",
                10L,
                2401L,
                502459L
        );
        mockMvc.perform(post("/api/internal/import/ipl/full")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/matches/{id}", 1072L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.team1.code").value("SRH"))
                .andExpect(jsonPath("$.data.players[20].teamCode").value("SRH"))
                .andExpect(jsonPath("$.data.players[20].fullName").value("Abhishek Sharma"));
    }
    private String adminAuthorization() {
        return "Basic " + Base64.getEncoder().encodeToString("admin:change-me".getBytes(StandardCharsets.UTF_8));
    }

    private void updateProfile(String token, String name, String city, String state, String country) throws Exception {
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "city", city,
                                "state", state,
                                "country", country
                        ))))
                .andExpect(status().isOk());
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
        payload.put("longestSixPlayerId", longestSixPlayerId);
        payload.put("bestStrikerPlayerId", bestStrikerPlayerId);
        payload.put("actualTeam1Score", actualTeam1Score);
        payload.put("actualTeam2Score", actualTeam2Score);
        payload.put("resultStatus", resultStatus);
        return objectMapper.writeValueAsString(payload);
    }
}






