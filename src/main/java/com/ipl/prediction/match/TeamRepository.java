package com.ipl.prediction.match;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByExternalTeamId(String externalTeamId);

    Optional<Team> findByCodeIgnoreCase(String code);

    Optional<Team> findByNameIgnoreCase(String name);
}
