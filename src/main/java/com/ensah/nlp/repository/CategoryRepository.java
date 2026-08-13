package com.ensah.nlp.repository;

import com.ensah.nlp.entity.Category;
import com.ensah.nlp.entity.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByDataset(Dataset dataset);
    List<Category> findByDatasetId(Long datasetId);
    void deleteByDatasetId(Long datasetId);
}
