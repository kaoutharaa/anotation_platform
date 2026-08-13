package com.ensah.nlp.repository;

import com.ensah.nlp.entity.Dataset;
import com.ensah.nlp.entity.Example;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExampleRepository extends JpaRepository<Example, Long> {
    List<Example> findByDataset(Dataset dataset);

    @Query("SELECT e FROM Example e WHERE e.dataset.id = :datasetId")
    List<Example> findByDatasetId(@Param("datasetId") Long datasetId);

    @Query("SELECT COUNT(e) FROM Example e WHERE e.dataset.id = :datasetId")
    long countByDatasetId(@Param("datasetId") Long datasetId);

    @Query("SELECT ts FROM Example ts WHERE ts.dataset.id = :datasetId AND ts.assignedCount < :minAnnotators")
    List<Example> findUnderAnnotatedByDataset(@Param("datasetId") Long datasetId,
                                                  @Param("minAnnotators") int minAnnotators);

    @Query("SELECT COUNT(DISTINCT a.example) FROM Annotation a WHERE a.example.dataset.id = :datasetId")
    long countAnnotatedTextsByDataset(@Param("datasetId") Long datasetId);
}
