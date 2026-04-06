package com.ipl.prediction.leaderboard;

import com.ipl.prediction.match.Match;
import com.ipl.prediction.match.MatchStatus;
import com.ipl.prediction.match.Player;
import com.ipl.prediction.match.Team;
import com.ipl.prediction.match.dto.MatchPlayerDto;
import com.ipl.prediction.match.dto.TeamSummaryDto;
import com.ipl.prediction.match.dto.VenueSummaryDto;
import com.ipl.prediction.matchresult.MatchResult;
import com.ipl.prediction.prediction.Prediction;
import com.ipl.prediction.scoring.dto.ActualResultDetailDto;
import com.ipl.prediction.scoring.dto.PredictionSelectionDetailDto;
import com.ipl.prediction.scoring.dto.ScoreMatchSummaryDto;

public final class ScoreDetailMapper {

    private ScoreDetailMapper() {
    }

    public static ScoreMatchSummaryDto toMatchSummary(Match match, MatchStatus resolvedStatus) {
        return new ScoreMatchSummaryDto(
                match.getId(),
                match.getMatchNumber(),
                match.getStage().name(),
                resolvedStatus.name(),
                match.getMatchStartTime(),
                match.getTimezone(),
                toTeamSummary(match.getTeam1()),
                toTeamSummary(match.getTeam2()),
                new VenueSummaryDto(match.getVenue().getId(), match.getVenue().getName(), match.getVenue().getCity(), match.getVenue().getCountry())
        );
    }

    public static PredictionSelectionDetailDto toPredictionDetail(Prediction prediction) {
        MatchPlayerDto bestEconomyBowler = toPlayerSummary(prediction.getBestEconomyBowlerPlayer());
        return new PredictionSelectionDetailDto(
                toTeamSummary(prediction.getPredictedWinnerTeam()),
                toTeamSummary(prediction.getPredictedTossWinnerTeam()),
                toPlayerSummary(prediction.getHighestRunScorerPlayer()),
                toPlayerSummary(prediction.getHighestWicketTakerPlayer()),
                toPlayerSummary(prediction.getMostSixesPlayer()),
                toPlayerSummary(prediction.getMostFoursPlayer()),
                toPlayerSummary(prediction.getMostCatchesPlayer()),
                toPlayerSummary(prediction.getManOfMatchPlayer()),
                bestEconomyBowler,
                bestEconomyBowler,
                toPlayerSummary(prediction.getBestStrikerPlayer()),
                prediction.getPredictedTeam1Score(),
                prediction.getPredictedTeam2Score()
        );
    }

    public static ActualResultDetailDto toActualResultDetail(MatchResult matchResult) {
        MatchPlayerDto bestEconomyBowler = toPlayerSummary(matchResult.getBestEconomyBowlerPlayer());
        return new ActualResultDetailDto(
                matchResult.getResultStatus().name(),
                toTeamSummary(matchResult.getActualWinnerTeam()),
                toTeamSummary(matchResult.getActualTossWinnerTeam()),
                toPlayerSummary(matchResult.getHighestRunScorerPlayer()),
                toPlayerSummary(matchResult.getHighestWicketTakerPlayer()),
                toPlayerSummary(matchResult.getMostSixesPlayer()),
                toPlayerSummary(matchResult.getMostFoursPlayer()),
                toPlayerSummary(matchResult.getMostCatchesPlayer()),
                toPlayerSummary(matchResult.getManOfMatchPlayer()),
                bestEconomyBowler,
                bestEconomyBowler,
                toPlayerSummary(matchResult.getBestStrikerPlayer()),
                matchResult.getActualTeam1Score(),
                matchResult.getActualTeam2Score()
        );
    }

    private static TeamSummaryDto toTeamSummary(Team team) {
        if (team == null) {
            return null;
        }
        return new TeamSummaryDto(team.getId(), team.getName(), team.getCode());
    }

    private static MatchPlayerDto toPlayerSummary(Player player) {
        if (player == null) {
            return null;
        }
        return new MatchPlayerDto(player.getId(), player.getFullName(), player.getTeam().getId(), player.getTeam().getCode(), player.getRole() == null ? null : player.getRole().name());
    }
}
