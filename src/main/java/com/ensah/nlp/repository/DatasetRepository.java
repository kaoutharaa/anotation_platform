package com.ensah.nlp.repository;

import com.ensah.nlp.entity.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface DatasetRepository extends JpaRepository<Dataset, Long> {
    @Query("SELECT d FROM Dataset d ORDER BY d.createdAt DESC")
    List<Dataset> findAllOrderByCreatedAtDesc();
}
