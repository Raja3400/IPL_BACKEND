package com.ipl.prediction.dataimport;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.PlayerSeed;
import com.ipl.prediction.dataimport.dto.PlayerRefreshSummaryDto;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.PlayerRepository;
import com.ipl.prediction.match.PlayerRole;
import com.ipl.prediction.match.Team;
import com.ipl.prediction.match.TeamRepository;
import com.ipl.prediction.sync.SequenceAlignmentService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class OfficialIplPlayerRefreshService {

    private final SeedLoader seedLoader;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final JdbcTemplate jdbcTemplate;
    private final SequenceAlignmentService sequenceAlignmentService;

    public OfficialIplPlayerRefreshService(
            SeedLoader seedLoader,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            JdbcTemplate jdbcTemplate,
            SequenceAlignmentService sequenceAlignmentService
    ) {
        this.seedLoader = seedLoader;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.sequenceAlignmentService = sequenceAlignmentService;
    }

    @Transactional
    public PlayerRefreshSummaryDto refreshPlayers() {
        List<PlayerSeed> seeds = seedLoader.load("players.json", new TypeReference<List<PlayerSeed>>() {});
        RoleOverrideLoadResult roleOverrideLoadResult = loadRoleOverrides();
        Set<Long> teamIds = new LinkedHashSet<>();
        long maxSeedId = 0L;
        for (PlayerSeed seed : seeds) {
            teamIds.add(seed.teamId());
            if (seed.id() != null && seed.id() > maxSeedId) {
                maxSeedId = seed.id();
            }
        }

        Map<Long, Team> teamsById = new HashMap<>();
        for (Team team : teamRepository.findAllById(teamIds)) {
            teamsById.put(team.getId(), team);
        }

        List<Player> existingPlayers = playerRepository.findAllByTeamIdInOrderByTeamIdAscIdAsc(teamIds);
        Map<Long, Player> existingById = new HashMap<>();
        Map<Long, Map<String, List<Player>>> existingByTeamAndName = new HashMap<>();
        long maxExistingId = 0L;
        for (Player player : existingPlayers) {
            existingById.put(player.getId(), player);
            maxExistingId = Math.max(maxExistingId, player.getId());
            existingByTeamAndName
                    .computeIfAbsent(player.getTeam().getId(), ignored -> new HashMap<>())
                    .computeIfAbsent(PlayerNameNormalizer.normalize(player.getFullName()), ignored -> new ArrayList<>())
                    .add(player);
        }

        long nextGeneratedId = Math.max(maxSeedId, maxExistingId) + 1;
        Set<Long> matchedExistingIds = new HashSet<>();
        Set<Long> pendingInsertIds = new HashSet<>();
        List<Object[]> inserts = new ArrayList<>();
        Map<Long, Player> updates = new LinkedHashMap<>();
        List<String> ambiguousNames = new ArrayList<>();
        List<Long> affectedPlayerIds = new ArrayList<>();
        Set<String> seenSeedKeys = new HashSet<>();
        int markedInactive = 0;

        for (PlayerSeed seed : seeds) {
            Team team = teamsById.get(seed.teamId());
            if (team == null) {
                throw new IllegalStateException("Team not found for player refresh: " + seed.teamId());
            }

            String cleanDisplayName = PlayerNameNormalizer.cleanDisplayName(seed.fullName());
            String normalizedName = PlayerNameNormalizer.normalize(cleanDisplayName);
            String seedKey = team.getId() + "::" + normalizedName;
            if (!seenSeedKeys.add(seedKey)) {
                ambiguousNames.add(cleanDisplayName + " (duplicate seed entry for " + team.getCode() + ")");
                continue;
            }

            List<Player> candidates = existingByTeamAndName
                    .getOrDefault(team.getId(), Map.of())
                    .getOrDefault(normalizedName, List.of())
                    .stream()
                    .filter(player -> !matchedExistingIds.contains(player.getId()))
                    .toList();

            Player matchedPlayer = resolveMatch(seed, team, candidates, existingById);
            if (matchedPlayer == null && candidates.size() > 1) {
                ambiguousNames.add(cleanDisplayName + " (ambiguous for " + team.getCode() + ")");
                continue;
            }

            PlayerRole resolvedRole = roleOverrideLoadResult.roleOverrides().get(normalizedName);
            if (resolvedRole == null) {
                resolvedRole = seed.role();
            }
            if (resolvedRole == null && matchedPlayer != null) {
                resolvedRole = matchedPlayer.getRole();
            }

            if (matchedPlayer == null) {
                long playerId = seed.id() != null && !existingById.containsKey(seed.id()) && !pendingInsertIds.contains(seed.id())
                        ? seed.id()
                        : nextGeneratedId++;
                inserts.add(new Object[]{playerId, cleanDisplayName, team.getId(), resolvedRole == null ? null : resolvedRole.name(), true, null});
                pendingInsertIds.add(playerId);
                affectedPlayerIds.add(playerId);
                continue;
            }

            matchedExistingIds.add(matchedPlayer.getId());
            affectedPlayerIds.add(matchedPlayer.getId());
            boolean changed = !matchedPlayer.getFullName().equals(cleanDisplayName)
                    || matchedPlayer.getTeam().getId() != team.getId()
                    || matchedPlayer.getRole() != resolvedRole
                    || !matchedPlayer.isActive();
            if (changed) {
                matchedPlayer.updateProfile(cleanDisplayName, team, resolvedRole, true, matchedPlayer.getExternalPlayerId());
                updates.put(matchedPlayer.getId(), matchedPlayer);
            }
        }

        for (Player existingPlayer : existingPlayers) {
            if (!matchedExistingIds.contains(existingPlayer.getId()) && existingPlayer.isActive()) {
                existingPlayer.updateProfile(
                        existingPlayer.getFullName(),
                        existingPlayer.getTeam(),
                        existingPlayer.getRole(),
                        false,
                        existingPlayer.getExternalPlayerId()
                );
                updates.put(existingPlayer.getId(), existingPlayer);
                markedInactive++;
            }
        }

        if (!inserts.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    """
                    INSERT INTO players (id, full_name, team_id, role, active, external_player_id)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    inserts
            );
            sequenceAlignmentService.alignTables("players");
        }
        if (!updates.isEmpty()) {
            playerRepository.saveAll(updates.values());
        }

        ambiguousNames.sort(String::compareTo);
        List<String> invalidRoleEntries = new ArrayList<>(roleOverrideLoadResult.invalidRoleEntries());
        invalidRoleEntries.sort(String::compareTo);

        return new PlayerRefreshSummaryDto(
                seeds.size(),
                inserts.size(),
                updates.size() - markedInactive,
                markedInactive,
                ambiguousNames,
                invalidRoleEntries,
                affectedPlayerIds
        );
    }

    private Player resolveMatch(PlayerSeed seed, Team team, List<Player> candidates, Map<Long, Player> existingById) {
        if (candidates.isEmpty()) {
            Player idMatch = existingById.get(seed.id());
            if (idMatch != null && idMatch.getTeam().getId().equals(team.getId())) {
                return idMatch;
            }
            return null;
        }
        if (candidates.size() == 1) {
            return candidates.get(0);
        }

        for (Player candidate : candidates) {
            if (candidate.getId().equals(seed.id())) {
                return candidate;
            }
        }

        List<Player> activeCandidates = candidates.stream().filter(Player::isActive).toList();
        if (activeCandidates.size() == 1) {
            return activeCandidates.get(0);
        }

        return null;
    }

    private RoleOverrideLoadResult loadRoleOverrides() {
        List<PlayerRolePatchService.PlayerRoleOverrideEntry> overrides = seedLoader.load(
                "player_roles_overrides.json",
                new TypeReference<List<PlayerRolePatchService.PlayerRoleOverrideEntry>>() {}
        );

        Map<String, PlayerRole> roleOverrides = new HashMap<>();
        List<String> invalidRoleEntries = new ArrayList<>();
        for (PlayerRolePatchService.PlayerRoleOverrideEntry override : overrides) {
            if (override.playerName() == null || override.playerName().isBlank()) {
                continue;
            }
            if (override.role() == null || override.role().isBlank()) {
                invalidRoleEntries.add(override.playerName() + " -> <blank>");
                continue;
            }
            try {
                roleOverrides.put(
                        PlayerNameNormalizer.normalize(override.playerName()),
                        PlayerRole.valueOf(override.role().trim().toUpperCase(Locale.ROOT))
                );
            } catch (IllegalArgumentException exception) {
                invalidRoleEntries.add(override.playerName() + " -> " + override.role());
            }
        }
        return new RoleOverrideLoadResult(roleOverrides, invalidRoleEntries);
    }

    private record RoleOverrideLoadResult(Map<String, PlayerRole> roleOverrides, List<String> invalidRoleEntries) {
    }
}
