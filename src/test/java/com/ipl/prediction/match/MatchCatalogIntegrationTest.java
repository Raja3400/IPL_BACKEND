package com.ipl.prediction.match;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MatchCatalogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TournamentRepository tournamentRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private VenueRepository venueRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private MatchSquadRepository matchSquadRepository;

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

    @Test
    void seededCricketCatalogExists() {
        assertThat(tournamentRepository.count()).isEqualTo(1);
        assertThat(teamRepository.count()).isEqualTo(10);
        assertThat(playerRepository.count()).isEqualTo(120);
        assertThat(venueRepository.count()).isEqualTo(6);
        assertThat(matchRepository.count()).isEqualTo(9);
        assertThat(matchSquadRepository.count()).isEqualTo(198);
    }

    @Test
    void listsMatchesInAscendingStartTimeOrderWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Matches fetched successfully"))
                .andExpect(jsonPath("$.data.length()").value(9))
                .andExpect(jsonPath("$.data[0].id").value(6))
                .andExpect(jsonPath("$.data[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.data[0].team1.code").value("MI"))
                .andExpect(jsonPath("$.data[1].id").value(7))
                .andExpect(jsonPath("$.data[8].id").value(5));
    }

    @Test
    void exposesUpcomingMatchAsLiveAfterScheduledStartTimePasses() throws Exception {
        jdbcTemplate.update("UPDATE matches SET status = 'UPCOMING', match_start_time = TIMESTAMP '2026-03-20 15:00:00' WHERE id = 1");

        mockMvc.perform(get("/api/matches/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.status").value("LIVE"));

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == 1)].status").value("LIVE"));
    }

    @Test
    void returnsMatchDetailsWithOnlySquadPlayersForTheMatch() throws Exception {
        mockMvc.perform(get("/api/matches/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Match details fetched successfully"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.team1.code").value("MI"))
                .andExpect(jsonPath("$.data.team2.code").value("CSK"))
                .andExpect(jsonPath("$.data.venue.name").value("Wankhede Stadium"))
                .andExpect(jsonPath("$.data.players.length()").value(22))
                .andExpect(jsonPath("$.data.players[0].teamCode").value("MI"))
                .andExpect(jsonPath("$.data.players[0].fullName").value("Rohit Sharma"))
                .andExpect(jsonPath("$.data.players[10].teamCode").value("MI"))
                .andExpect(jsonPath("$.data.players[11].teamCode").value("CSK"))
                .andExpect(jsonPath("$.data.players[11].fullName").value("Ruturaj Gaikwad"));
    }

    @Test
    void returnsNotFoundForUnknownMatch() throws Exception {
        mockMvc.perform(get("/api/matches/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Match not found"));
    }
}
