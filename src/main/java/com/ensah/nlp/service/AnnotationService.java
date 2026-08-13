package com.ensah.nlp.service;

import com.ensah.nlp.entity.*;
import com.ensah.nlp.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AnnotationService {

    private final AnnotationRepository annotationRepository;
    private final AssignmentRepository assignmentRepository;
    private final ExampleRepository exampleRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public Annotation saveAnnotation(Long userId, Long exampleId, Long categoryId, Long durationSeconds) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Example example = exampleRepository.findById(exampleId)
                .orElseThrow(() -> new IllegalArgumentException("Example not found"));
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));

        // Upsert annotation
        Annotation annotation = annotationRepository.findByUserAndExample(user, example)
                .orElse(Annotation.builder().user(user).example(example).build());

        annotation.setCategory(category);
        annotation.setDurationSeconds(durationSeconds);
        if (annotation.getAnnotatedAt() == null) {
            annotation.setAnnotatedAt(LocalDateTime.now());
        }
        Annotation saved = annotationRepository.save(annotation);

        // Mark assignment as completed
        assignmentRepository.findByUserAndExample(user, example).ifPresent(a -> {
            a.setCompleted(true);
            a.setCompletedAt(LocalDateTime.now());
            assignmentRepository.save(a);
        });

        return saved;
    }

    @Transactional(readOnly = true)
    public List<Assignment> getPendingAssignments(Long userId) {
        return assignmentRepository.findAllPendingByUser(userId);
    }

    @Transactional(readOnly = true)
    public Optional<Annotation> getAnnotation(Long userId, Long exampleId) {
        User user = userRepository.findById(userId).orElseThrow();
        Example ts = exampleRepository.findById(exampleId).orElseThrow();
        return annotationRepository.findByUserAndExample(user, ts);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAnnotatorStats(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        long totalAnnotated = annotationRepository.countByUser(user);
        long totalAssigned = assignmentRepository.countTotalByUser(userId);
        long pending = assignmentRepository.countByUserAndCompleted(user, false);
        Double avgDuration = annotationRepository.getAverageDurationByUser(userId);
        List<Object[]> distribution = annotationRepository.getCategoryDistributionByUser(userId);

        Map<String, Long> catDist = new LinkedHashMap<>();
        for (Object[] row : distribution) {
            catDist.put((String) row[0], (Long) row[1]);
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalAnnotated", totalAnnotated);
        stats.put("totalAssigned", totalAssigned);
        stats.put("pending", pending);
        stats.put("avgDurationSeconds", avgDuration != null ? Math.round(avgDuration) : 0);
        stats.put("categoryDistribution", catDist);
        stats.put("completionRate", totalAssigned > 0 ? (totalAnnotated * 100.0 / totalAssigned) : 0.0);
        return stats;
    }

    @Transactional(readOnly = true)
    public List<Annotation> getAnnotationsForDataset(Long datasetId) {
        return annotationRepository.findByDatasetId(datasetId);
    }

    @Transactional(readOnly = true)
    public long countAnnotationsByDataset(Long datasetId) {
        return annotationRepository.countByDatasetId(datasetId);
    }

    @Transactional(readOnly = true)
    public Map<Long, List<Annotation>> getAnnotationsGroupedBySample(Long datasetId) {
        List<Annotation> all = annotationRepository.findByDatasetId(datasetId);
        Map<Long, List<Annotation>> grouped = new HashMap<>();
        for (Annotation a : all) {
            grouped.computeIfAbsent(a.getExample().getId(), k -> new ArrayList<>()).add(a);
        }
        return grouped;
    }

    public String exportToCsv(Long datasetId) {
        List<Annotation> annotations = annotationRepository.findByDatasetId(datasetId);
        StringBuilder sb = new StringBuilder();
        sb.append("id,text1,text2,category,annotator,annotated_at,duration_seconds,is_spammer\n");
        for (Annotation ann : annotations) {
            Example ts = ann.getExample();
            sb.append(escape(ts.getExternalId())).append(",")
              .append(escape(!ts.getTexts().isEmpty() ? ts.getTexts().get(0) : "")).append(",")
              .append(escape(ts.getTexts().size() > 1 ? ts.getTexts().get(1) : "")).append(",")
              .append(escape(ann.getCategory().getName())).append(",")
              .append(escape(ann.getUser().getUsername())).append(",")
              .append(ann.getAnnotatedAt()).append(",")
              .append(ann.getDurationSeconds() != null ? ann.getDurationSeconds() : "").append(",")
              .append(ann.getUser().isSpammer() ? "true" : "false").append("\n");
        }
        return sb.toString();
    }
    
    public String exportToCsvForTraining(Long datasetId) {
        List<Annotation> annotations = annotationRepository.findByDatasetId(datasetId);
        StringBuilder sb = new StringBuilder();
        sb.append("id,text1,text2,category,annotator,annotated_at,duration_seconds\n");
        for (Annotation ann : annotations) {
            if (ann.getUser().isSpammer()) continue; // Ignore spammers for training
            Example ts = ann.getExample();
            sb.append(escape(ts.getExternalId())).append(",")
              .append(escape(!ts.getTexts().isEmpty() ? ts.getTexts().get(0) : "")).append(",")
              .append(escape(ts.getTexts().size() > 1 ? ts.getTexts().get(1) : "")).append(",")
              .append(escape(ann.getCategory().getName())).append(",")
              .append(escape(ann.getUser().getUsername())).append(",")
              .append(ann.getAnnotatedAt()).append(",")
              .append(ann.getDurationSeconds() != null ? ann.getDurationSeconds() : "").append("\n");
        }
        return sb.toString();
    }

    public String exportToJson(Long datasetId) throws Exception {
        List<Annotation> annotations = annotationRepository.findByDatasetId(datasetId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < annotations.size(); i++) {
            Annotation ann = annotations.get(i);
            Example ts = ann.getExample();
            sb.append("{")
              .append("\"id\":\"").append(ts.getExternalId()).append("\",")
              .append("\"text1\":").append(jsonEsc(!ts.getTexts().isEmpty() ? ts.getTexts().get(0) : "")).append(",")
              .append("\"text2\":").append(jsonEsc(ts.getTexts().size() > 1 ? ts.getTexts().get(1) : "")).append(",")
              .append("\"category\":").append(jsonEsc(ann.getCategory().getName())).append(",")
              .append("\"annotator\":").append(jsonEsc(ann.getUser().getUsername())).append(",")
              .append("\"annotated_at\":\"").append(ann.getAnnotatedAt()).append("\",")
              .append("\"is_spammer\":").append(ann.getUser().isSpammer() ? "true" : "false")
              .append("}");
            if (i < annotations.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    private String escape(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"") || v.contains("\n"))
            return "\"" + v.replace("\"", "\"\"") + "\"";
        return v;
    }

    private String jsonEsc(String v) {
        if (v == null) return "null";
        return "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"")
                       .replace("\n", "\\n").replace("\r", "") + "\"";
    }
}
