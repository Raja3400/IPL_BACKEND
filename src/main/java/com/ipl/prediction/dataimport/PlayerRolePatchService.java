package com.ipl.prediction.dataimport;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.PlayerSeed;
import com.ipl.prediction.dataimport.dto.PlayerRolePatchSummaryDto;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.PlayerRepository;
import com.ipl.prediction.match.PlayerRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
@Service
public class PlayerRolePatchService {

    private final SeedLoader seedLoader;
    private final PlayerRepository playerRepository;

    public PlayerRolePatchService(SeedLoader seedLoader, PlayerRepository playerRepository) {
        this.seedLoader = seedLoader;
        this.playerRepository = playerRepository;
    }

    @Transactional
    public PlayerRolePatchSummaryDto applyRoleOverrides() {
        List<PlayerRoleOverrideEntry> overrides = seedLoader.load("player_roles_overrides.json", new TypeReference<List<PlayerRoleOverrideEntry>>() {});
        List<PlayerSeed> officialPlayers = seedLoader.load("players.json", new TypeReference<List<PlayerSeed>>() {});
        List<Player> players = playerRepository.findAll();
        Map<String, List<Player>> playersByNormalizedName = new HashMap<>();
        Map<Long, Player> playersById = new HashMap<>();
        Map<String, List<Long>> officialPlayerIdsByNormalizedName = new HashMap<>();
        Map<String, List<Long>> officialPlayerIdsByCompactName = new HashMap<>();
        Map<Long, String> officialCompactNamesById = new HashMap<>();

        for (PlayerSeed playerSeed : officialPlayers) {
            String normalizedName = PlayerNameNormalizer.normalize(playerSeed.fullName());
            String compactName = compactName(normalizedName);
            officialPlayerIdsByNormalizedName
                    .computeIfAbsent(normalizedName, ignored -> new ArrayList<>())
                    .add(playerSeed.id());
            officialPlayerIdsByCompactName
                    .computeIfAbsent(compactName, ignored -> new ArrayList<>())
                    .add(playerSeed.id());
            officialCompactNamesById.put(playerSeed.id(), compactName);
        }

        for (Player player : players) {
            playersById.put(player.getId(), player);
            playersByNormalizedName
                    .computeIfAbsent(PlayerNameNormalizer.normalize(player.getFullName()), ignored -> new ArrayList<>())
                    .add(player);
        }

        List<String> unmatchedNames = new ArrayList<>();
        List<String> invalidRoleEntries = new ArrayList<>();
        List<Player> changedPlayers = new ArrayList<>();
        int unchanged = 0;

        for (PlayerRoleOverrideEntry override : overrides) {
            PlayerRole role = parseRole(override.role(), override.playerName(), invalidRoleEntries);
            if (role == null) {
                continue;
            }

            String normalizedName = PlayerNameNormalizer.normalize(override.playerName());
            List<Long> preferredOfficialPlayerIds = resolveOfficialPlayerIds(
                    normalizedName,
                    officialPlayerIdsByNormalizedName,
                    officialPlayerIdsByCompactName,
                    officialCompactNamesById
            );
            List<Player> matches = resolveMatches(
                    playersByNormalizedName.get(normalizedName),
                    preferredOfficialPlayerIds,
                    playersById
            );
            if (matches == null || matches.isEmpty()) {
                unmatchedNames.add(override.playerName());
                continue;
            }
            if (matches.size() > 1) {
                unmatchedNames.add(override.playerName() + " (ambiguous)");
                continue;
            }

            Player player = matches.get(0);
            if (player.getRole() == role) {
                unchanged++;
                continue;
            }

            player.updateRole(role);
            changedPlayers.add(player);
        }

        if (!changedPlayers.isEmpty()) {
            playerRepository.saveAll(changedPlayers);
        }

        return new PlayerRolePatchSummaryDto(
                overrides.size(),
                changedPlayers.size(),
                unchanged,
                unmatchedNames,
                invalidRoleEntries
        );
    }

    private List<Long> resolveOfficialPlayerIds(
            String normalizedName,
            Map<String, List<Long>> officialPlayerIdsByNormalizedName,
            Map<String, List<Long>> officialPlayerIdsByCompactName,
            Map<Long, String> officialCompactNamesById
    ) {
        List<Long> exactMatches = officialPlayerIdsByNormalizedName.get(normalizedName);
        if (exactMatches != null && !exactMatches.isEmpty()) {
            return exactMatches;
        }

        String compactName = compactName(normalizedName);
        List<Long> compactMatches = officialPlayerIdsByCompactName.get(compactName);
        if (compactMatches != null && !compactMatches.isEmpty()) {
            return compactMatches;
        }

        String compactWithoutLeadingInitial = compactName(removeLeadingInitial(normalizedName));
        if (!compactWithoutLeadingInitial.equals(compactName)) {
            List<Long> compactMatchesWithoutLeadingInitial = officialPlayerIdsByCompactName.get(compactWithoutLeadingInitial);
            if (compactMatchesWithoutLeadingInitial != null && !compactMatchesWithoutLeadingInitial.isEmpty()) {
                return compactMatchesWithoutLeadingInitial;
            }
            compactName = compactWithoutLeadingInitial;
        }

        Long nearMatch = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Map.Entry<Long, String> officialEntry : officialCompactNamesById.entrySet()) {
            int distance = levenshteinDistance(compactName, officialEntry.getValue());
            if (distance > 1) {
                continue;
            }
            if (distance < bestDistance) {
                bestDistance = distance;
                nearMatch = officialEntry.getKey();
            } else if (distance == bestDistance) {
                nearMatch = null;
            }
        }

        return nearMatch == null ? List.of() : List.of(nearMatch);
    }

    private List<Player> resolveMatches(
            List<Player> databaseMatches,
            List<Long> officialPlayerIds,
            Map<Long, Player> playersById
    ) {
        if ((databaseMatches == null || databaseMatches.isEmpty()) && officialPlayerIds != null && !officialPlayerIds.isEmpty()) {
            List<Player> officialMatches = new ArrayList<>();
            for (Long officialPlayerId : officialPlayerIds) {
                Player player = playersById.get(officialPlayerId);
                if (player != null) {
                    officialMatches.add(player);
                }
            }
            return officialMatches;
        }
        if (databaseMatches == null || databaseMatches.isEmpty()) {
            return databaseMatches;
        }
        if (databaseMatches.size() == 1 || officialPlayerIds == null || officialPlayerIds.isEmpty()) {
            return databaseMatches;
        }

        List<Player> officialMatches = new ArrayList<>();
        for (Player player : databaseMatches) {
            if (officialPlayerIds.contains(player.getId())) {
                officialMatches.add(player);
            }
        }

        return officialMatches.isEmpty() ? databaseMatches : officialMatches;
    }

    private String compactName(String normalizedName) {
        return normalizedName.replace(" ", "");
    }

    private String removeLeadingInitial(String normalizedName) {
        String[] tokens = normalizedName.split(" ");
        if (tokens.length > 1 && tokens[0].length() == 1) {
            return String.join(" ", java.util.Arrays.copyOfRange(tokens, 1, tokens.length));
        }
        return normalizedName;
    }

    private int levenshteinDistance(String left, String right) {
        if (left.equals(right)) {
            return 0;
        }
        if (left.isEmpty()) {
            return right.length();
        }
        if (right.isEmpty()) {
            return left.length();
        }

        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int index = 0; index <= right.length(); index++) {
            previous[index] = index;
        }

        for (int leftIndex = 1; leftIndex <= left.length(); leftIndex++) {
            current[0] = leftIndex;
            for (int rightIndex = 1; rightIndex <= right.length(); rightIndex++) {
                int substitutionCost = left.charAt(leftIndex - 1) == right.charAt(rightIndex - 1) ? 0 : 1;
                current[rightIndex] = Math.min(
                        Math.min(current[rightIndex - 1] + 1, previous[rightIndex] + 1),
                        previous[rightIndex - 1] + substitutionCost
                );
            }

            int[] temp = previous;
            previous = current;
            current = temp;
        }

        return previous[right.length()];
    }

    private PlayerRole parseRole(String rawRole, String playerName, List<String> invalidRoleEntries) {
        if (rawRole == null || rawRole.isBlank()) {
            invalidRoleEntries.add(playerName + " -> <blank>");
            return null;
        }
        try {
            return PlayerRole.valueOf(rawRole.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            invalidRoleEntries.add(playerName + " -> " + rawRole);
            return null;
        }
    }

    public record PlayerRoleOverrideEntry(String playerName, String role) {
    }
}
