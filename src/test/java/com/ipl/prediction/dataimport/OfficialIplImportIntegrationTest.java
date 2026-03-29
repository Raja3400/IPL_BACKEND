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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
                .andExpect(jsonPath("$.data.players.fetched").value(247))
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

        Long predictionMatchId = jdbcTemplate.queryForObject(
                """
                SELECT MIN(m.id)
                FROM matches m
                WHERE m.id >= 1001
                  AND m.match_start_time > CURRENT_TIMESTAMP
                  AND EXISTS (SELECT 1 FROM match_squads ms WHERE ms.match_id = m.id)
                """,
                Long.class
        );
        assertNotNull(predictionMatchId);

        mockMvc.perform(get("/api/matches/{id}", predictionMatchId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.players.length()").isNotEmpty());

        mockMvc.perform(get("/api/matches/{id}", 1021L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchNumber").value(21))
                .andExpect(jsonPath("$.data.team1.code").value("SRH"))
                .andExpect(jsonPath("$.data.team2.code").value("RR"))
                .andExpect(jsonPath("$.data.venue.city").value("Hyderabad"));

        MatchFixture fixture = loadFixture(predictionMatchId);
        String alphaToken = authenticate("+919877770002");
        updateProfile(alphaToken, "Official Alpha", "Bengaluru", "Karnataka", "India");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + alphaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(predictionJson(
                                fixture.matchId(),
                                fixture.team1Id(),
                                fixture.team2Id(),
                                fixture.team1PlayerId(),
                                fixture.team2PlayerId(),
                                fixture.team1PlayerId(),
                                fixture.team2PlayerId(),
                                fixture.team1PlayerId(),
                                fixture.team1PlayerId(),
                                fixture.team2PlayerId(),
                                fixture.team1PlayerId(),
                                186,
                                179
                        )))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/internal/match-results")
                        .header("Authorization", adminAuthorization())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchResultJson(
                                fixture.matchId(),
                                fixture.team1Id(),
                                fixture.team2Id(),
                                fixture.team1PlayerId(),
                                fixture.team2PlayerId(),
                                fixture.team1PlayerId(),
                                fixture.team2PlayerId(),
                                fixture.team1PlayerId(),
                                fixture.team1PlayerId(),
                                fixture.team2PlayerId(),
                                fixture.team1PlayerId(),
                                186,
                                179,
                                "FINAL"
                        )))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/internal/scoring/run/{matchId}", fixture.matchId())
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.processedPredictions").value(1));

        mockMvc.perform(get("/api/predictions/{matchId}/score", fixture.matchId())
                        .header("Authorization", "Bearer " + alphaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPoints").value(150))
                .andExpect(jsonPath("$.data.myPrediction.team1Score").value(186))
                .andExpect(jsonPath("$.data.actualResult.team2Score").value(179));

        mockMvc.perform(get("/api/leaderboards/matches/{matchId}", fixture.matchId())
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
    void playerRefreshPreservesIdsAndSoftDeactivatesRemovedPlayers() throws Exception {
        importFull();

        Long miTeamId = jdbcTemplate.queryForObject("SELECT id FROM teams WHERE code = 'MI'", Long.class);
        Long hardikId = jdbcTemplate.queryForObject(
                "SELECT id FROM players WHERE team_id = ? AND full_name = 'Hardik Pandya'",
                Long.class,
                miTeamId
        );
        assertNotNull(miTeamId);
        assertNotNull(hardikId);

        jdbcTemplate.update(
                "UPDATE players SET full_name = ?, active = false, role = NULL WHERE id = ?",
                "  Hardik   Pandya *  ",
                hardikId
        );
        jdbcTemplate.update(
                "INSERT INTO players (id, full_name, team_id, role, active) VALUES (?, ?, ?, ?, ?)",
                999999L,
                "Legacy Example",
                miTeamId,
                null,
                true
        );

        mockMvc.perform(post("/api/internal/import/ipl/players")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fetched").value(247));

        Map<String, Object> hardik = jdbcTemplate.queryForMap(
                "SELECT full_name, active, role FROM players WHERE id = ?",
                hardikId
        );
        assertEquals("Hardik Pandya", hardik.get("full_name"));
        assertTrue((Boolean) hardik.get("active"));
        assertEquals("ALL_ROUNDER", hardik.get("role"));

        Boolean legacyActive = jdbcTemplate.queryForObject(
                "SELECT active FROM players WHERE id = ?",
                Boolean.class,
                999999L
        );
        assertNotNull(legacyActive);
        assertFalse(legacyActive);

        Integer tbaCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM players WHERE role = 'TBA'",
                Integer.class
        );
        assertEquals(0, tbaCount);
    }

    @Test
    void squadRegenerationOnlyTouchesUpcomingMatchesAndIsIdempotent() throws Exception {
        importFull();

        Long upcomingMatchId = jdbcTemplate.queryForObject(
                """
                SELECT MAX(m.id)
                FROM matches m
                WHERE m.id >= 1001
                  AND m.match_start_time > CURRENT_TIMESTAMP
                  AND EXISTS (SELECT 1 FROM match_squads ms WHERE ms.match_id = m.id)
                """,
                Long.class
        );
        assertNotNull(upcomingMatchId);

        Long upcomingSquadRowId = jdbcTemplate.queryForObject(
                "SELECT id FROM match_squads WHERE match_id = ? ORDER BY id LIMIT 1",
                Long.class,
                upcomingMatchId
        );
        Map<String, Object> upcomingTeams = jdbcTemplate.queryForMap(
                "SELECT team1_id, team2_id FROM matches WHERE id = ?",
                upcomingMatchId
        );
        Long upcomingTeam1Id = ((Number) upcomingTeams.get("team1_id")).longValue();
        Long upcomingTeam2Id = ((Number) upcomingTeams.get("team2_id")).longValue();
        Map<String, Object> outsider = jdbcTemplate.queryForMap(
                "SELECT team_id, id FROM players WHERE active = true AND team_id NOT IN (?, ?) ORDER BY id LIMIT 1",
                upcomingTeam1Id,
                upcomingTeam2Id
        );
        Long outsiderTeamId = ((Number) outsider.get("team_id")).longValue();
        Long outsiderPlayerId = ((Number) outsider.get("id")).longValue();
        Long historicalPlayerId = jdbcTemplate.queryForObject(
                "SELECT id FROM players WHERE team_id = ? ORDER BY id LIMIT 1",
                Long.class,
                outsiderTeamId
        );
        assertNotNull(upcomingSquadRowId);
        assertNotNull(historicalPlayerId);

        jdbcTemplate.update("UPDATE matches SET status = 'COMPLETED' WHERE id = ?", 1001L);
        jdbcTemplate.update("UPDATE match_squads SET team_id = ?, player_id = ? WHERE id = ?", outsiderTeamId, outsiderPlayerId, upcomingSquadRowId);
        jdbcTemplate.update(
                "INSERT INTO match_squads (id, match_id, team_id, player_id, is_playing_xi) VALUES (?, ?, ?, ?, ?)",
                999998L,
                1001L,
                outsiderTeamId,
                historicalPlayerId,
                null
        );

        mockMvc.perform(post("/api/internal/import/ipl/squads")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk());

        Integer upcomingWrongRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM match_squads WHERE match_id = ? AND team_id = ? AND player_id = ?",
                Integer.class,
                upcomingMatchId,
                outsiderTeamId,
                outsiderPlayerId
        );
        Integer historicalRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM match_squads WHERE match_id = ? AND team_id = ? AND player_id = ?",
                Integer.class,
                1001L,
                outsiderTeamId,
                historicalPlayerId
        );
        assertEquals(0, upcomingWrongRows);
        assertEquals(1, historicalRows);

        Integer totalRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM match_squads WHERE match_id = ?",
                Integer.class,
                upcomingMatchId
        );
        Integer distinctRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT CONCAT(team_id, ':', player_id)) FROM match_squads WHERE match_id = ?",
                Integer.class,
                upcomingMatchId
        );
        assertEquals(totalRows, distinctRows);

        mockMvc.perform(post("/api/internal/import/ipl/squads")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.inserted").value(0))
                .andExpect(jsonPath("$.data.updated").value(0))
                .andExpect(jsonPath("$.data.failed").value(0));
    }

    private void importFull() throws Exception {
        mockMvc.perform(post("/api/internal/import/ipl/full")
                        .header("Authorization", adminAuthorization()))
                .andExpect(status().isOk());
    }

    private MatchFixture loadFixture(Long matchId) {
        Map<String, Object> match = jdbcTemplate.queryForMap(
                "SELECT team1_id, team2_id FROM matches WHERE id = ?",
                matchId
        );
        Long team1Id = ((Number) match.get("team1_id")).longValue();
        Long team2Id = ((Number) match.get("team2_id")).longValue();

        List<Long> team1Players = jdbcTemplate.queryForList(
                "SELECT player_id FROM match_squads WHERE match_id = ? AND team_id = ? ORDER BY player_id",
                Long.class,
                matchId,
                team1Id
        );
        List<Long> team2Players = jdbcTemplate.queryForList(
                "SELECT player_id FROM match_squads WHERE match_id = ? AND team_id = ? ORDER BY player_id",
                Long.class,
                matchId,
                team2Id
        );

        return new MatchFixture(matchId, team1Id, team2Id, team1Players.getFirst(), team2Players.getFirst());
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

    private record MatchFixture(Long matchId, Long team1Id, Long team2Id, Long team1PlayerId, Long team2PlayerId) {
    }
}
