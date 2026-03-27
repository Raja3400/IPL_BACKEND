package com.ipl.prediction.match;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MatchSquadRepository extends JpaRepository<MatchSquad, Long> {

    List<MatchSquad> findAllByMatchIdOrderByTeamIdAscPlayerIdAsc(Long matchId);

    List<MatchSquad> findAllByMatchId(Long matchId);

    Optional<MatchSquad> findByMatchIdAndTeamIdAndPlayerId(Long matchId, Long teamId, Long playerId);

    boolean existsByMatchIdAndPlayerId(Long matchId, Long playerId);
}
