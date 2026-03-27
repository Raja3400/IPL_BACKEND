package com.ipl.prediction.dataimport;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.MatchSeed;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.MatchSquadSeed;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.PlayerSeed;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.TeamSeed;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.TournamentSeed;
import com.ipl.prediction.dataimport.OfficialIplSeedRecords.VenueSeed;
import com.ipl.prediction.dataimport.dto.ImportSummaryDto;
import com.ipl.prediction.dataimport.dto.OfficialIplFullImportResponseDto;
import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.MatchRepository;
import com.ipl.prediction.match.MatchSquad;
import com.ipl.prediction.match.MatchSquadRepository;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.PlayerRepository;
import com.ipl.prediction.match.Team;
import com.ipl.prediction.match.TeamRepository;
import com.ipl.prediction.match.Tournament;
import com.ipl.prediction.match.TournamentRepository;
import com.ipl.prediction.match.Venue;
import com.ipl.prediction.match.VenueRepository;
import com.ipl.prediction.sync.SequenceAlignmentService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

@Service
public class OfficialIplImportService {

    private final SeedLoader seedLoader;
    private final TournamentRepository tournamentRepository;
    private final TeamRepository teamRepository;
    private final VenueRepository venueRepository;
    private final PlayerRepository playerRepository;
    private final MatchRepository matchRepository;
    private final MatchSquadRepository matchSquadRepository;
    private final JdbcTemplate jdbcTemplate;
    private final SequenceAlignmentService sequenceAlignmentService;
    private final PlayerRolePatchService playerRolePatchService;

    public OfficialIplImportService(
            SeedLoader seedLoader,
            TournamentRepository tournamentRepository,
            TeamRepository teamRepository,
            VenueRepository venueRepository,
            PlayerRepository playerRepository,
            MatchRepository matchRepository,
            MatchSquadRepository matchSquadRepository,
            JdbcTemplate jdbcTemplate,
            SequenceAlignmentService sequenceAlignmentService,
            PlayerRolePatchService playerRolePatchService
    ) {
        this.seedLoader = seedLoader;
        this.tournamentRepository = tournamentRepository;
        this.teamRepository = teamRepository;
        this.venueRepository = venueRepository;
        this.playerRepository = playerRepository;
        this.matchRepository = matchRepository;
        this.matchSquadRepository = matchSquadRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.sequenceAlignmentService = sequenceAlignmentService;
        this.playerRolePatchService = playerRolePatchService;
    }

    @Transactional
    public OfficialIplFullImportResponseDto importFull() {
        ImportSummaryDto tournament = importTournament();
        ImportSummaryDto teams = importTeams();
        ImportSummaryDto venues = importVenues();
        ImportSummaryDto players = importPlayers();
        playerRolePatchService.applyRoleOverrides();
        ImportSummaryDto matches = importMatches();
        ImportSummaryDto squads = importMatchSquads();
        return new OfficialIplFullImportResponseDto(tournament, teams, venues, players, matches, squads);
    }

    @Transactional
    public ImportSummaryDto importTournament() {
        TournamentSeed seed = seedLoader.load("tournament.json", TournamentSeed.class);
        Tournament existing = tournamentRepository.findById(seed.id()).orElse(null);
        boolean created = existing == null;
        if (created) {
            jdbcTemplate.update(
                    """
                    INSERT INTO tournaments (id, name, season_year, start_date, end_date, status, external_series_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    seed.id(),
                    seed.name(),
                    seed.seasonYear(),
                    seed.startDate(),
                    seed.endDate(),
                    seed.status().name(),
                    null
            );
            sequenceAlignmentService.alignTables("tournaments");
        } else {
            existing.updateDetails(seed.name(), seed.seasonYear(), seed.startDate(), seed.endDate(), seed.status(), null);
            tournamentRepository.save(existing);
        }

        return new ImportSummaryDto("tournament", 1, created ? 1 : 0, created ? 0 : 1, 0, "Tournament import completed", List.of(seed.id()));
    }

    @Transactional
    public ImportSummaryDto importTeams() {
        List<TeamSeed> seeds = seedLoader.load("teams.json", new TypeReference<List<TeamSeed>>() {});
        Map<Long, Team> existingById = mapById(teamRepository.findAllById(extractIds(seeds, TeamSeed::id)));
        List<Object[]> inserts = new ArrayList<>();
        List<Team> updates = new ArrayList<>();
        List<Long> ids = new ArrayList<>();

        for (TeamSeed seed : seeds) {
            Team existing = existingById.get(seed.id());
            if (existing == null) {
                inserts.add(new Object[]{seed.id(), seed.name(), seed.shortName(), seed.code(), seed.city(), seed.active(), null});
            } else {
                existing.updateDetails(seed.name(), seed.shortName(), seed.code(), seed.city(), seed.active(), null);
                updates.add(existing);
            }
            ids.add(seed.id());
        }

        if (!inserts.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    """
                    INSERT INTO teams (id, name, short_name, code, city, active, external_team_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    inserts
            );
            sequenceAlignmentService.alignTables("teams");
        }
        if (!updates.isEmpty()) {
            teamRepository.saveAll(updates);
        }

        return new ImportSummaryDto("teams", seeds.size(), inserts.size(), updates.size(), 0, "Team import completed", ids);
    }

    @Transactional
    public ImportSummaryDto importVenues() {
        List<VenueSeed> seeds = seedLoader.load("venues.json", new TypeReference<List<VenueSeed>>() {});
        Map<Long, Venue> existingById = mapById(venueRepository.findAllById(extractIds(seeds, VenueSeed::id)));
        List<Object[]> inserts = new ArrayList<>();
        List<Venue> updates = new ArrayList<>();
        List<Long> ids = new ArrayList<>();

        for (VenueSeed seed : seeds) {
            Venue existing = existingById.get(seed.id());
            if (existing == null) {
                inserts.add(new Object[]{seed.id(), seed.name(), seed.city(), seed.country(), seed.timezone()});
            } else {
                existing.updateDetails(seed.name(), seed.city(), seed.country(), seed.timezone());
                updates.add(existing);
            }
            ids.add(seed.id());
        }

        if (!inserts.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    """
                    INSERT INTO venues (id, name, city, country, timezone)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    inserts
            );
            sequenceAlignmentService.alignTables("venues");
        }
        if (!updates.isEmpty()) {
            venueRepository.saveAll(updates);
        }

        return new ImportSummaryDto("venues", seeds.size(), inserts.size(), updates.size(), 0, "Venue import completed", ids);
    }

    @Transactional
    public ImportSummaryDto importPlayers() {
        List<PlayerSeed> seeds = seedLoader.load("players.json", new TypeReference<List<PlayerSeed>>() {});
        Map<Long, Player> existingById = mapById(playerRepository.findAllById(extractIds(seeds, PlayerSeed::id)));
        Map<Long, Team> teamsById = mapById(teamRepository.findAllById(extractIds(seeds, PlayerSeed::teamId)));
        List<Object[]> inserts = new ArrayList<>();
        List<Player> updates = new ArrayList<>();
        List<Long> ids = new ArrayList<>();

        for (PlayerSeed seed : seeds) {
            Team team = teamsById.get(seed.teamId());
            if (team == null) {
                throw new IllegalStateException("Team not found for player import: " + seed.teamId());
            }

            Player existing = existingById.get(seed.id());
            if (existing == null) {
                inserts.add(new Object[]{seed.id(), seed.fullName(), team.getId(), seed.role() == null ? null : seed.role().name(), seed.active(), null});
            } else {
                existing.updateProfile(seed.fullName(), team, seed.role(), seed.active(), null);
                updates.add(existing);
            }
            ids.add(seed.id());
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
            playerRepository.saveAll(updates);
        }

        return new ImportSummaryDto("players", seeds.size(), inserts.size(), updates.size(), 0, "Player import completed", ids);
    }

    @Transactional
    public ImportSummaryDto importMatches() {
        TournamentSeed tournamentSeed = seedLoader.load("tournament.json", TournamentSeed.class);
        Tournament tournament = tournamentRepository.findById(tournamentSeed.id())
                .orElseThrow(() -> new IllegalStateException("Tournament must be imported before matches"));
        List<MatchSeed> seeds = seedLoader.load("matches.json", new TypeReference<List<MatchSeed>>() {});
        Map<Long, Match> existingById = mapById(matchRepository.findAllById(extractIds(seeds, MatchSeed::id)));
        Map<Long, Team> teamsById = mapById(teamRepository.findAllById(extractTeamIds(seeds)));
        Map<Long, Venue> venuesById = mapById(venueRepository.findAllById(extractIds(seeds, MatchSeed::venueId)));
        List<Object[]> inserts = new ArrayList<>();
        List<Match> updates = new ArrayList<>();
        List<Long> ids = new ArrayList<>();

        for (MatchSeed seed : seeds) {
            Team team1 = teamsById.get(seed.team1Id());
            Team team2 = teamsById.get(seed.team2Id());
            Venue venue = venuesById.get(seed.venueId());
            if (team1 == null) {
                throw new IllegalStateException("Team not found for match import: " + seed.team1Id());
            }
            if (team2 == null) {
                throw new IllegalStateException("Team not found for match import: " + seed.team2Id());
            }
            if (venue == null) {
                throw new IllegalStateException("Venue not found for match import: " + seed.venueId());
            }

            Match existing = existingById.get(seed.id());
            if (existing == null) {
                inserts.add(new Object[]{
                        seed.id(), tournament.getId(), seed.matchNumber(), seed.stage().name(), team1.getId(), team2.getId(),
                        venue.getId(), Timestamp.valueOf(seed.matchStartTime()), seed.timezone(), seed.status().name(), null
                });
            } else {
                existing.updateDetails(tournament, seed.matchNumber(), seed.stage(), team1, team2, venue, seed.matchStartTime(), seed.timezone(), seed.status(), null);
                updates.add(existing);
            }
            ids.add(seed.id());
        }

        if (!inserts.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    """
                    INSERT INTO matches (
                        id, tournament_id, match_number, stage, team1_id, team2_id,
                        venue_id, match_start_time, timezone, status, external_match_id
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    inserts
            );
            sequenceAlignmentService.alignTables("matches");
        }
        if (!updates.isEmpty()) {
            matchRepository.saveAll(updates);
        }

        return new ImportSummaryDto("matches", seeds.size(), inserts.size(), updates.size(), 0, "Match import completed", ids);
    }

    @Transactional
    public ImportSummaryDto importMatchSquads() {
        List<MatchSquadSeed> seeds = seedLoader.load("match_squads.json", new TypeReference<List<MatchSquadSeed>>() {});
        Set<Long> seedIds = extractIds(seeds, MatchSquadSeed::id);
        Set<Long> matchIds = extractIds(seeds, MatchSquadSeed::matchId);
        deleteStaleMatchSquads(matchIds, seedIds);
        Map<Long, MatchSquad> existingById = mapById(matchSquadRepository.findAllById(seedIds));
        Map<Long, Match> matchesById = mapById(matchRepository.findAllById(matchIds));
        Map<Long, Team> teamsById = mapById(teamRepository.findAllById(extractIds(seeds, MatchSquadSeed::teamId)));
        Map<Long, Player> playersById = mapById(playerRepository.findAllById(extractIds(seeds, MatchSquadSeed::playerId)));
        List<Object[]> inserts = new ArrayList<>();
        List<MatchSquad> updates = new ArrayList<>();
        List<Long> ids = new ArrayList<>();

        for (MatchSquadSeed seed : seeds) {
            Match match = matchesById.get(seed.matchId());
            Team team = teamsById.get(seed.teamId());
            Player player = playersById.get(seed.playerId());
            if (match == null) {
                throw new IllegalStateException("Match not found for squad import: " + seed.matchId());
            }
            if (team == null) {
                throw new IllegalStateException("Team not found for squad import: " + seed.teamId());
            }
            if (player == null) {
                throw new IllegalStateException("Player not found for squad import: " + seed.playerId());
            }

            MatchSquad existing = existingById.get(seed.id());
            if (existing == null) {
                inserts.add(new Object[]{seed.id(), match.getId(), team.getId(), player.getId(), seed.isPlayingXi()});
            } else {
                existing.updateDetails(match, team, player, seed.isPlayingXi());
                updates.add(existing);
            }
            ids.add(seed.id());
        }

        if (!inserts.isEmpty()) {
            jdbcTemplate.batchUpdate(
                    """
                    INSERT INTO match_squads (id, match_id, team_id, player_id, is_playing_xi)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    inserts
            );
            sequenceAlignmentService.alignTables("match_squads");
        }
        if (!updates.isEmpty()) {
            matchSquadRepository.saveAll(updates);
        }

        return new ImportSummaryDto("match-squads", seeds.size(), inserts.size(), updates.size(), 0, "Match squad import completed", ids);
    }

    private void deleteStaleMatchSquads(Set<Long> matchIds, Set<Long> seedIds) {
        if (matchIds.isEmpty()) {
            return;
        }

        StringBuilder sql = new StringBuilder("DELETE FROM match_squads WHERE match_id IN (");
        sql.append(String.join(", ", Collections.nCopies(matchIds.size(), "?"))).append(")");

        List<Object> params = new ArrayList<>(matchIds);
        if (!seedIds.isEmpty()) {
            sql.append(" AND id NOT IN (");
            sql.append(String.join(", ", Collections.nCopies(seedIds.size(), "?"))).append(")");
            params.addAll(seedIds);
        }

        jdbcTemplate.update(sql.toString(), params.toArray());
    }
    private <T> Set<Long> extractIds(List<T> items, Function<T, Long> extractor) {
        Set<Long> ids = new HashSet<>();
        for (T item : items) {
            ids.add(extractor.apply(item));
        }
        return ids;
    }

    private Set<Long> extractTeamIds(List<MatchSeed> seeds) {
        Set<Long> ids = new HashSet<>();
        for (MatchSeed seed : seeds) {
            ids.add(seed.team1Id());
            ids.add(seed.team2Id());
        }
        return ids;
    }

    private <T> Map<Long, T> mapById(Iterable<T> items) {
        Map<Long, T> map = new HashMap<>();
        for (T item : items) {
            Long id = extractEntityId(item);
            map.put(id, item);
        }
        return map;
    }

    private Long extractEntityId(Object item) {
        if (item instanceof Tournament tournament) {
            return tournament.getId();
        }
        if (item instanceof Team team) {
            return team.getId();
        }
        if (item instanceof Venue venue) {
            return venue.getId();
        }
        if (item instanceof Player player) {
            return player.getId();
        }
        if (item instanceof Match match) {
            return match.getId();
        }
        if (item instanceof MatchSquad squad) {
            return squad.getId();
        }
        throw new IllegalArgumentException("Unsupported entity type for id extraction: " + item.getClass().getName());
    }
}
