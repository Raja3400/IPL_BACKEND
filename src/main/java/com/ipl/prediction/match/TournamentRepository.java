package com.ipl.prediction.match;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {

    Optional<Tournament> findByExternalSeriesId(String externalSeriesId);

    Optional<Tournament> findByNameIgnoreCaseAndSeasonYear(String name, Integer seasonYear);

    List<Tournament> findAllByStatusOrderBySeasonYearDescIdDesc(TournamentStatus status);
}