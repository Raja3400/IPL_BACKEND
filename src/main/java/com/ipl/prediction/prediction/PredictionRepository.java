package com.ipl.prediction.prediction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    Optional<Prediction> findByUserIdAndMatchId(Long userId, Long matchId);

    List<Prediction> findAllByUserId(Long userId);

    List<Prediction> findAllByUserIdOrderBySubmittedAtDesc(Long userId);

    List<Prediction> findAllByMatchIdOrderBySubmittedAtAsc(Long matchId);

    boolean existsByUserIdAndMatchId(Long userId, Long matchId);
}
