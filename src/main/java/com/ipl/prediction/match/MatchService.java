package com.ipl.prediction.match;

import com.ipl.prediction.common.exception.NotFoundException;
import com.ipl.prediction.match.dto.MatchDetailDto;
import com.ipl.prediction.match.dto.MatchListItemDto;
import com.ipl.prediction.match.dto.MatchPlayerDto;
import com.ipl.prediction.match.dto.TeamSummaryDto;
import com.ipl.prediction.match.dto.VenueSummaryDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final MatchSquadRepository matchSquadRepository;
    private final TournamentRepository tournamentRepository;
    private final MatchStatusResolver matchStatusResolver;

    public MatchService(
            MatchRepository matchRepository,
            MatchSquadRepository matchSquadRepository,
            TournamentRepository tournamentRepository,
            MatchStatusResolver matchStatusResolver
    ) {
        this.matchRepository = matchRepository;
        this.matchSquadRepository = matchSquadRepository;
        this.tournamentRepository = tournamentRepository;
        this.matchStatusResolver = matchStatusResolver;
    }

    @Transactional(readOnly = true)
    public List<MatchListItemDto> listMatches() {
        Tournament preferredTournament = selectPreferredTournament();
        List<Match> matches = preferredTournament == null
                ? matchRepository.findAllByOrderByMatchStartTimeAscIdAsc()
                : matchRepository.findAllByTournamentIdOrderByMatchStartTimeAscIdAsc(preferredTournament.getId());
        return matches.stream()
                .map(this::toListItem)
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchDetailDto getMatchDetails(Long matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new NotFoundException("Match not found"));

        List<MatchPlayerDto> players = matchSquadRepository.findAllByMatchIdOrderByTeamIdAscPlayerIdAsc(matchId)
                .stream()
                .map(squad -> new MatchPlayerDto(
                        squad.getPlayer().getId(),
                        squad.getPlayer().getFullName(),
                        squad.getTeam().getId(),
                        squad.getTeam().getCode(),
                        squad.getPlayer().getRole() == null ? null : squad.getPlayer().getRole().name()
                ))
                .toList();

        return new MatchDetailDto(
                match.getId(),
                match.getMatchNumber(),
                match.getStage().name(),
                matchStatusResolver.resolve(match).name(),
                match.getMatchStartTime(),
                match.getTimezone(),
                toTeamSummary(match.getTeam1()),
                toTeamSummary(match.getTeam2()),
                toVenueSummary(match.getVenue()),
                players
        );
    }

    private Tournament selectPreferredTournament() {
        return tournamentRepository.findAllByStatusOrderBySeasonYearDescIdDesc(TournamentStatus.ACTIVE)
                .stream()
                .max(Comparator
                        .comparingInt((Tournament tournament) -> matchRepository.findAllByTournamentIdOrderByMatchStartTimeAscIdAsc(tournament.getId()).size())
                        .thenComparing(Tournament::getSeasonYear)
                        .thenComparing(Tournament::getId))
                .orElse(null);
    }

    private MatchListItemDto toListItem(Match match) {
        return new MatchListItemDto(
                match.getId(),
                match.getMatchNumber(),
                match.getStage().name(),
                toTeamSummary(match.getTeam1()),
                toTeamSummary(match.getTeam2()),
                toVenueSummary(match.getVenue()),
                match.getMatchStartTime(),
                match.getTimezone(),
                matchStatusResolver.resolve(match).name()
        );
    }

    private TeamSummaryDto toTeamSummary(Team team) {
        return new TeamSummaryDto(team.getId(), team.getName(), team.getCode());
    }

    private VenueSummaryDto toVenueSummary(Venue venue) {
        return new VenueSummaryDto(venue.getId(), venue.getName(), venue.getCity(), venue.getCountry());
    }
}
