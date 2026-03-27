package com.ipl.prediction.dataimport;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.PlayerSeed;
import com.ipl.prediction.dataimport.dto.PlayerRolePatchSummaryDto;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.PlayerRepository;
import com.ipl.prediction.match.PlayerRole;
import com.ipl.prediction.match.Team;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlayerRolePatchServiceTest {

    @Test
    void appliesValidOverrideCorrectly() {
        Player player = player("MS Dhoni", null);
        PlayerRolePatchService playerRolePatchService = serviceWithOverrides(
                List.of(new PlayerRolePatchService.PlayerRoleOverrideEntry("MS Dhoni", "WICKET_KEEPER")),
                List.of(player)
        );

        PlayerRolePatchSummaryDto summary = playerRolePatchService.applyRoleOverrides();

        assertThat(player.getRole()).isEqualTo(PlayerRole.WICKET_KEEPER);
        assertThat(summary.applied()).isEqualTo(1);
        assertThat(summary.invalidRoleEntries()).isEmpty();
        assertThat(summary.unmatchedNames()).isEmpty();
    }

    @Test
    void rejectsInvalidRole() {
        Player player = player("MS Dhoni", null);
        PlayerRepository playerRepository = mock(PlayerRepository.class);
        when(playerRepository.findAll()).thenReturn(List.of(player));

        PlayerRolePatchService playerRolePatchService = new PlayerRolePatchService(
                new StubSeedLoader(List.of(new PlayerRolePatchService.PlayerRoleOverrideEntry("MS Dhoni", "TBA")), List.of()),
                playerRepository
        );

        PlayerRolePatchSummaryDto summary = playerRolePatchService.applyRoleOverrides();

        assertThat(summary.applied()).isZero();
        assertThat(summary.invalidRoleEntries()).containsExactly("MS Dhoni -> TBA");
        verify(playerRepository, never()).saveAll(any());
    }

    @Test
    void reportsUnmatchedPlayerName() {
        PlayerRolePatchService playerRolePatchService = serviceWithOverrides(
                List.of(new PlayerRolePatchService.PlayerRoleOverrideEntry("Unknown Player", "BATTER")),
                List.of(player("MS Dhoni", null))
        );

        PlayerRolePatchSummaryDto summary = playerRolePatchService.applyRoleOverrides();

        assertThat(summary.unmatchedNames()).containsExactly("Unknown Player");
        assertThat(summary.applied()).isZero();
    }

    @Test
    void normalizesCaseSpacingAndPunctuationSafely() {
        Player player = player("M.S. Dhoni", null);
        PlayerRolePatchService playerRolePatchService = serviceWithOverrides(
                List.of(new PlayerRolePatchService.PlayerRoleOverrideEntry("  ms   dhoni  ", "WICKET_KEEPER")),
                List.of(player)
        );

        PlayerRolePatchSummaryDto summary = playerRolePatchService.applyRoleOverrides();

        assertThat(summary.applied()).isEqualTo(1);
        assertThat(player.getRole()).isEqualTo(PlayerRole.WICKET_KEEPER);
    }

    @Test
    void repeatedPatchRunIsIdempotent() {
        Player player = player("Ruturaj Gaikwad", null);
        PlayerRepository playerRepository = mock(PlayerRepository.class);
        when(playerRepository.findAll()).thenReturn(List.of(player));

        PlayerRolePatchService playerRolePatchService = new PlayerRolePatchService(
                new StubSeedLoader(List.of(new PlayerRolePatchService.PlayerRoleOverrideEntry("Ruturaj Gaikwad", "BATTER")), List.of()),
                playerRepository
        );

        PlayerRolePatchSummaryDto firstRun = playerRolePatchService.applyRoleOverrides();
        PlayerRolePatchSummaryDto secondRun = playerRolePatchService.applyRoleOverrides();

        assertThat(firstRun.applied()).isEqualTo(1);
        assertThat(secondRun.applied()).isZero();
        assertThat(secondRun.unchanged()).isEqualTo(1);
        verify(playerRepository, times(1)).saveAll(List.of(player));
    }

    @Test
    void prefersOfficialImportedPlayerWhenHistoricalDuplicateExists() {
        Player historicalPlayer = player("Hardik Pandya", PlayerRole.ALL_ROUNDER);
        historicalPlayer.assignId(5L);
        Player importedPlayer = player("Hardik Pandya", null);
        importedPlayer.assignId(2505L);

        PlayerRepository playerRepository = mock(PlayerRepository.class);
        when(playerRepository.findAll()).thenReturn(List.of(historicalPlayer, importedPlayer));

        PlayerRolePatchService playerRolePatchService = new PlayerRolePatchService(
                new StubSeedLoader(
                        List.of(new PlayerRolePatchService.PlayerRoleOverrideEntry("Hardik Pandya", "ALL_ROUNDER")),
                        List.of(new PlayerSeed(2505L, "Hardik Pandya", 1L, null, true, null, null))
                ),
                playerRepository
        );

        PlayerRolePatchSummaryDto summary = playerRolePatchService.applyRoleOverrides();

        assertThat(summary.applied()).isEqualTo(1);
        assertThat(summary.unmatchedNames()).isEmpty();
        assertThat(importedPlayer.getRole()).isEqualTo(PlayerRole.ALL_ROUNDER);
        verify(playerRepository, times(1)).saveAll(List.of(importedPlayer));
    }

    @Test
    void matchesSpacingVariantAgainstOfficialImportedPlayer() {
        Player importedPlayer = player("Suryakumar Yadav", null);
        importedPlayer.assignId(2517L);

        PlayerRepository playerRepository = mock(PlayerRepository.class);
        when(playerRepository.findAll()).thenReturn(List.of(importedPlayer));

        PlayerRolePatchService playerRolePatchService = new PlayerRolePatchService(
                new StubSeedLoader(
                        List.of(new PlayerRolePatchService.PlayerRoleOverrideEntry("Surya Kumar Yadav", "BATTER")),
                        List.of(new PlayerSeed(2517L, "Suryakumar Yadav", 1L, null, true, null, null))
                ),
                playerRepository
        );

        PlayerRolePatchSummaryDto summary = playerRolePatchService.applyRoleOverrides();

        assertThat(summary.applied()).isEqualTo(1);
        assertThat(importedPlayer.getRole()).isEqualTo(PlayerRole.BATTER);
    }

    @Test
    void matchesMinorSpellingVariantAgainstOfficialImportedPlayer() {
        Player importedPlayer = player("Tilak Verma", null);
        importedPlayer.assignId(2518L);

        PlayerRepository playerRepository = mock(PlayerRepository.class);
        when(playerRepository.findAll()).thenReturn(List.of(importedPlayer));

        PlayerRolePatchService playerRolePatchService = new PlayerRolePatchService(
                new StubSeedLoader(
                        List.of(new PlayerRolePatchService.PlayerRoleOverrideEntry("N. Tilak Varma", "BATTER")),
                        List.of(new PlayerSeed(2518L, "Tilak Verma", 1L, null, true, null, null))
                ),
                playerRepository
        );

        PlayerRolePatchSummaryDto summary = playerRolePatchService.applyRoleOverrides();

        assertThat(summary.applied()).isEqualTo(1);
        assertThat(importedPlayer.getRole()).isEqualTo(PlayerRole.BATTER);
    }

    private PlayerRolePatchService serviceWithOverrides(
            List<PlayerRolePatchService.PlayerRoleOverrideEntry> overrides,
            List<Player> players
    ) {
        PlayerRepository playerRepository = mock(PlayerRepository.class);
        when(playerRepository.findAll()).thenReturn(players);
        return new PlayerRolePatchService(new StubSeedLoader(overrides, List.of()), playerRepository);
    }

    private Player player(String name, PlayerRole role) {
        Team team = new Team("Test Team", "TT", "TT", "Test City", true, null);
        return new Player(name, team, role, true, null);
    }

    private static final class StubSeedLoader extends SeedLoader {

        private final List<PlayerRolePatchService.PlayerRoleOverrideEntry> overrides;
        private final List<PlayerSeed> playerSeeds;

        private StubSeedLoader(
                List<PlayerRolePatchService.PlayerRoleOverrideEntry> overrides,
                List<PlayerSeed> playerSeeds
        ) {
            super(new DefaultResourceLoader(), new ObjectMapper(), "seed/ipl2026");
            this.overrides = overrides;
            this.playerSeeds = playerSeeds;
        }

        @Override
        public <T> T load(String fileName, TypeReference<T> typeReference) {
            if ("player_roles_overrides.json".equals(fileName)) {
                @SuppressWarnings("unchecked")
                T castValue = (T) overrides;
                return castValue;
            }
            if ("players.json".equals(fileName)) {
                @SuppressWarnings("unchecked")
                T castValue = (T) playerSeeds;
                return castValue;
            }
            throw new IllegalArgumentException("Unexpected seed file: " + fileName);
        }
    }
}
