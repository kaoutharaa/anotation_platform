package com.ensah.nlp.repository;

import com.ensah.nlp.entity.Assignment;
import com.ensah.nlp.entity.Example;
import com.ensah.nlp.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByUser(User user);
    List<Assignment> findByUserAndCompleted(User user, boolean completed);
    Optional<Assignment> findByUserAndExample(User user, Example example);
    boolean existsByUserAndExample(User user, Example example);

    @Query("SELECT a FROM Assignment a WHERE a.user.id = :userId AND a.completed = false " +
           "AND a.example.dataset.id = :datasetId ORDER BY a.assignedAt")
    List<Assignment> findPendingByUserAndDataset(@Param("userId") Long userId,
                                                  @Param("datasetId") Long datasetId);

    long countByUserAndCompleted(User user, boolean completed);

    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM Assignment a WHERE a.example IN (SELECT e FROM Example e WHERE e.dataset.id = :datasetId)")
    void deleteByDatasetId(@Param("datasetId") Long datasetId);

    @Query("SELECT COUNT(a) FROM Assignment a WHERE a.user.id = :userId")
    long countTotalByUser(@Param("userId") Long userId);

    @Query("SELECT a FROM Assignment a JOIN FETCH a.example ts JOIN FETCH ts.dataset " +
           "WHERE a.user.id = :userId AND a.completed = false ORDER BY a.assignedAt")
    List<Assignment> findAllPendingByUser(@Param("userId") Long userId);

    @Query("SELECT DISTINCT a.user FROM Assignment a JOIN a.example e WHERE e.dataset.id = :datasetId")
    List<User> findAssignedUsersByDatasetId(@Param("datasetId") Long datasetId);
    @Query("SELECT a.example.dataset.id, a.example.dataset.name, COUNT(a), " +
           "SUM(CASE WHEN a.completed = true THEN 1 ELSE 0 END), MAX(a.deadline) " +
           "FROM Assignment a WHERE a.user.id = :userId GROUP BY a.example.dataset.id, a.example.dataset.name")
    List<Object[]> getDatasetSummariesForUser(@Param("userId") Long userId);

    @Query("SELECT a FROM Assignment a WHERE a.user = :user AND a.example.dataset.id = :datasetId ORDER BY a.id ASC")
    List<Assignment> findDatasetAssignmentsForUser(@Param("user") User user, @Param("datasetId") Long datasetId);

    @Query("SELECT a.user.id, COUNT(a) FROM Assignment a WHERE a.example.dataset.id = :datasetId GROUP BY a.user.id")
    List<Object[]> getAssignmentCountByUserForDataset(@Param("datasetId") Long datasetId);
}
