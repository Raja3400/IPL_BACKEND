package com.ipl.prediction.dataimport;

import com.ipl.prediction.dataimport.dto.MatchSquadRegenerationSummaryDto;
import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.MatchRepository;
import com.ipl.prediction.match.MatchSquad;
import com.ipl.prediction.match.MatchSquadRepository;
import com.ipl.prediction.match.MatchStatus;
import com.ipl.prediction.match.MatchStatusResolver;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.PlayerRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class UpcomingMatchSquadRegenerationService {

    private final MatchRepository matchRepository;
    private final MatchSquadRepository matchSquadRepository;
    private final PlayerRepository playerRepository;
    private final MatchStatusResolver matchStatusResolver;
    private final JdbcTemplate jdbcTemplate;

    public UpcomingMatchSquadRegenerationService(
            MatchRepository matchRepository,
            MatchSquadRepository matchSquadRepository,
            PlayerRepository playerRepository,
            MatchStatusResolver matchStatusResolver,
            JdbcTemplate jdbcTemplate
    ) {
        this.matchRepository = matchRepository;
        this.matchSquadRepository = matchSquadRepository;
        this.playerRepository = playerRepository;
        this.matchStatusResolver = matchStatusResolver;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public MatchSquadRegenerationSummaryDto regenerateUpcomingMatchSquads() {
        List<Match> upcomingMatches = matchRepository.findAllByOrderByMatchStartTimeAscIdAsc()
                .stream()
                .filter(match -> matchStatusResolver.resolve(match) == MatchStatus.UPCOMING)
                .toList();

        Set<Long> teamIds = new LinkedHashSet<>();
        for (Match match : upcomingMatches) {
            teamIds.add(match.getTeam1().getId());
            teamIds.add(match.getTeam2().getId());
        }

        Map<Long, List<Player>> activePlayersByTeam = new HashMap<>();
        for (Player player : playerRepository.findAllByTeamIdInOrderByTeamIdAscIdAsc(teamIds)) {
            if (!player.isActive()) {
                continue;
            }
            activePlayersByTeam.computeIfAbsent(player.getTeam().getId(), ignored -> new ArrayList<>()).add(player);
        }
        for (List<Player> players : activePlayersByTeam.values()) {
            players.sort(Comparator.comparing(Player::getId));
        }

        List<Object[]> inserts = new ArrayList<>();
        List<Object[]> updates = new ArrayList<>();
        List<Object[]> deletes = new ArrayList<>();
        List<Long> processedMatchIds = new ArrayList<>();
        int regeneratedRows = 0;

        for (Match match : upcomingMatches) {
            processedMatchIds.add(match.getId());
            List<MatchSquad> existingRows = matchSquadRepository.findAllByMatchId(match.getId());
            Map<String, MatchSquad> existingByKey = new LinkedHashMap<>();
            for (MatchSquad row : existingRows) {
                String key = row.getTeam().getId() + "::" + row.getPlayer().getId();
                MatchSquad previous = existingByKey.putIfAbsent(key, row);
                if (previous != null) {
                    deletes.add(new Object[]{row.getId()});
                }
            }

            regeneratedRows += reconcileTeam(match, match.getTeam1().getId(), activePlayersByTeam, existingByKey, inserts, updates);
            regeneratedRows += reconcileTeam(match, match.getTeam2().getId(), activePlayersByTeam, existingByKey, inserts, updates);
            for (MatchSquad staleRow : existingByKey.values()) {
                deletes.add(new Object[]{staleRow.getId()});
            }
        }

        if (!deletes.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    "DELETE FROM match_squads WHERE id = ?",
                    deletes
            );
        }
        if (!updates.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    """
                    UPDATE match_squads
                    SET match_id = ?, team_id = ?, player_id = ?, is_playing_xi = ?
                    WHERE id = ?
                    """,
                    updates
            );
        }
        if (!inserts.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    """
                    INSERT INTO match_squads (match_id, team_id, player_id, is_playing_xi)
                    VALUES (?, ?, ?, ?)
                    """,
                    inserts
            );
        }

        return new MatchSquadRegenerationSummaryDto(
                upcomingMatches.size(),
                inserts.size(),
                updates.size(),
                deletes.size(),
                regeneratedRows,
                processedMatchIds
        );
    }

    private int reconcileTeam(
            Match match,
            Long teamId,
            Map<Long, List<Player>> activePlayersByTeam,
            Map<String, MatchSquad> existingByKey,
            List<Object[]> inserts,
            List<Object[]> updates
    ) {
        int regenerated = 0;
        for (Player player : activePlayersByTeam.getOrDefault(teamId, List.of())) {
            String key = teamId + "::" + player.getId();
            MatchSquad existing = existingByKey.remove(key);
            if (existing == null) {
                inserts.add(new Object[]{match.getId(), player.getTeam().getId(), player.getId(), null});
            } else if (existing.isPlayingXi() != null) {
                updates.add(new Object[]{match.getId(), player.getTeam().getId(), player.getId(), null, existing.getId()});
            }
            regenerated++;
        }
        return regenerated;
    }
}
