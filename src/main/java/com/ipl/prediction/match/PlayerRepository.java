package com.ipl.prediction.match;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    Optional<Player> findByExternalPlayerId(String externalPlayerId);

    Optional<Player> findByFullNameIgnoreCaseAndTeamId(String fullName, Long teamId);

    List<Player> findAllByTeamIdInOrderByTeamIdAscIdAsc(Collection<Long> teamIds);
}
