package com.ensah.nlp.repository;

import com.ensah.nlp.entity.TrainingHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface TrainingHistoryRepository extends JpaRepository<TrainingHistory, Long> {
    List<TrainingHistory> findByDatasetIdOrderByStartedAtDesc(Long datasetId);

    @Query("SELECT t FROM TrainingHistory t JOIN FETCH t.dataset JOIN FETCH t.launchedBy " +
           "ORDER BY t.startedAt DESC")
    List<TrainingHistory> findAllWithDetails();
}
