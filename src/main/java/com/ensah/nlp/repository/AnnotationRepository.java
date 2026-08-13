package com.ensah.nlp.repository;

import com.ensah.nlp.entity.Annotation;
import com.ensah.nlp.entity.Example;
import com.ensah.nlp.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnnotationRepository extends JpaRepository<Annotation, Long> {
    Optional<Annotation> findByUserAndExample(User user, Example example);
    List<Annotation> findByUser(User user);
    List<Annotation> findByExample(Example example);
    long countByUser(User user);

    @Query("SELECT a FROM Annotation a WHERE a.example.dataset.id = :datasetId")
    List<Annotation> findByDatasetId(@Param("datasetId") Long datasetId);

    @Query("SELECT COUNT(a) FROM Annotation a WHERE a.example.dataset.id = :datasetId")
    long countByDatasetId(@Param("datasetId") Long datasetId);

    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM Annotation a WHERE a.example IN (SELECT e FROM Example e WHERE e.dataset.id = :datasetId)")
    void deleteByDatasetId(@Param("datasetId") Long datasetId);

    @Query("SELECT a FROM Annotation a WHERE a.user.id = :userId ORDER BY a.annotatedAt DESC")
    List<Annotation> findByUserIdOrderByDate(@Param("userId") Long userId);

    @Query("SELECT a.category.name, COUNT(a) FROM Annotation a WHERE a.user.id = :userId " +
           "GROUP BY a.category.name")
    List<Object[]> getCategoryDistributionByUser(@Param("userId") Long userId);

    @Query("SELECT AVG(a.durationSeconds) FROM Annotation a WHERE a.user.id = :userId " +
           "AND a.durationSeconds IS NOT NULL")
    Double getAverageDurationByUser(@Param("userId") Long userId);

    @Query("SELECT a.user.id, COUNT(a) FROM Annotation a WHERE a.example.dataset.id = :datasetId " +
           "GROUP BY a.user.id")
    List<Object[]> getAnnotationCountByUserForDataset(@Param("datasetId") Long datasetId);

    @Query("SELECT a FROM Annotation a JOIN FETCH a.user JOIN FETCH a.category " +
           "WHERE a.example.id = :exampleId")
    List<Annotation> findByExampleWithDetails(@Param("exampleId") Long exampleId);
    @Query("SELECT COUNT(DISTINCT a.example) FROM Annotation a WHERE a.example.dataset.id = :datasetId")
    long countAnnotatedExamplesByDatasetId(@Param("datasetId") Long datasetId);
}
