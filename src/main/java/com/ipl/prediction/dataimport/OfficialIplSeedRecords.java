package com.ipl.prediction.dataimport;

import com.ipl.prediction.match.MatchStage;
import com.ipl.prediction.match.MatchStatus;
import com.ipl.prediction.match.PlayerRole;
import com.ipl.prediction.match.TournamentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class OfficialIplSeedRecords {

    private OfficialIplSeedRecords() {
    }

    public record TournamentSeed(
            Long id,
            String name,
            Integer seasonYear,
            LocalDate startDate,
            LocalDate endDate,
            TournamentStatus status,
            String timezone,
            String sourceType,
            List<String> sourceUrls
    ) {
    }

    public record TeamSeed(
            Long id,
            String name,
            String shortName,
            String code,
            String city,
            boolean active,
            String sourceType,
            String sourceUrl
    ) {
    }

    public record VenueSeed(
            Long id,
            String name,
            String city,
            String country,
            String timezone,
            String sourceType,
            String sourceUrl
    ) {
    }

    public record PlayerSeed(
            Long id,
            String fullName,
            Long teamId,
            PlayerRole role,
            boolean active,
            String sourceType,
            String sourceUrl
    ) {
    }

    public record MatchSeed(
            Long id,
            Integer tournamentSeasonYear,
            Integer matchNumber,
            MatchStage stage,
            Long team1Id,
            Long team2Id,
            Long venueId,
            LocalDateTime matchStartTime,
            String timezone,
            MatchStatus status,
            String sourceType,
            String sourceUrl
    ) {
    }

    public record MatchSquadSeed(
            Long id,
            Long matchId,
            Long teamId,
            Long playerId,
            Boolean isPlayingXi,
            String sourceType,
            String sourceUrl
    ) {
    }
}