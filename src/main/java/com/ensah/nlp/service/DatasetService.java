package com.ensah.nlp.service;

import com.ensah.nlp.entity.*;
import com.ensah.nlp.repository.*;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVParserBuilder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class DatasetService {

    private final DatasetRepository datasetRepository;
    private final CategoryRepository categoryRepository;
    private final ExampleRepository exampleRepository;
    private final AssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final AnnotationRepository annotationRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.annotation.min-annotators-per-text:3}")
    private int minAnnotatorsPerText;

    // ---- Dataset CRUD ----

    public Dataset createDataset(String name, String description, Dataset.TaskType taskType) {
        Dataset dataset = Dataset.builder()
                .name(name)
                .description(description)
                .taskType(taskType)
                .build();
        return datasetRepository.save(dataset);
    }

    public Dataset getDatasetById(Long id) {
        return datasetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Dataset not found: " + id));
    }

    public List<Dataset> getAllDatasets() {
        return datasetRepository.findAllOrderByCreatedAtDesc();
    }

    public void deleteDataset(Long id) {
        annotationRepository.deleteByDatasetId(id);
        assignmentRepository.deleteByDatasetId(id);
        datasetRepository.deleteById(id);
    }

    // ---- Category Management ----

    public void setCategories(Long datasetId, List<String> names, List<String> colors) {
        Dataset dataset = getDatasetById(datasetId);
        categoryRepository.deleteByDatasetId(datasetId);
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i).trim();
            if (!name.isBlank()) {
                String color = (colors != null && i < colors.size()) ? colors.get(i) : "#6c757d";
                Category cat = Category.builder().name(name).color(color).dataset(dataset).build();
                categoryRepository.save(cat);
            }
        }
    }

    public List<Category> getCategoriesForDataset(Long datasetId) {
        return categoryRepository.findByDatasetId(datasetId);
    }

    // ---- Data Import ----

    public int importFromCsv(Long datasetId, MultipartFile file) throws Exception {
        Dataset dataset = getDatasetById(datasetId);
        int count = 0;
        
        byte[] bytes = file.getBytes();
        String content = new String(bytes, StandardCharsets.UTF_8);
        
        // Handle UTF-8 BOM
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }
        
        // Detect separator
        String firstLine = content.split("\n")[0];
        char separator = firstLine.contains(";") ? ';' : ',';
        
        try (CSVReader reader = new CSVReaderBuilder(new StringReader(content))
                .withCSVParser(new CSVParserBuilder().withSeparator(separator).build())
                .build()) {
            
            String[] headers = reader.readNext();
            if (headers == null) throw new IllegalArgumentException("Empty CSV file");

            Map<String, Integer> colMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                colMap.put(headers[i].trim().toLowerCase(), i);
            }

            String[] row;
            while ((row = reader.readNext()) != null) {
                // Expanded list of column names to match common NLP datasets
                String text1 = getValue(row, colMap, "text1", "text", "tweet", "sentence1", "sentence", "phrase1", "phrase", "content", "texte", "message");
                String text2 = getValue(row, colMap, "text2", "sentence2", "phrase2", "question2");
                String extId = getValue(row, colMap, "id", "index", "no");

                if (text1 != null && !text1.isBlank()) {
                    List<String> texts = new ArrayList<>();
                    texts.add(text1);
                    if (text2 != null && !text2.isBlank()) {
                        texts.add(text2);
                    }
                    Example ts = Example.builder()
                            .texts(texts)
                            .externalId(extId != null ? extId : String.valueOf(count + 1))
                            .dataset(dataset)
                            .assignedCount(0)
                            .build();
                    exampleRepository.save(ts);
                    count++;
                }
            }
        }
        log.info("Imported {} text samples into dataset {}", count, datasetId);
        return count;
    }

    public int importFromJson(Long datasetId, MultipartFile file) throws Exception {
        Dataset dataset = getDatasetById(datasetId);
        int count = 0;
        JsonNode root = objectMapper.readTree(file.getInputStream());
        if (root.isArray()) {
            for (JsonNode node : root) {
                String text1 = getJsonField(node, "text1", "text", "sentence1");
                String text2 = getJsonField(node, "text2", "sentence2");
                String extId = getJsonField(node, "id", "index");
                if (text1 != null && !text1.isBlank()) {
                    List<String> texts = new ArrayList<>();
                    texts.add(text1);
                    if (text2 != null && !text2.isBlank()) {
                        texts.add(text2);
                    }
                    Example ts = Example.builder()
                            .texts(texts)
                            .externalId(extId != null ? extId : String.valueOf(count + 1))
                            .dataset(dataset).assignedCount(0).build();
                    exampleRepository.save(ts);
                    count++;
                }
            }
        }
        log.info("Imported {} text samples from JSON into dataset {}", count, datasetId);
        return count;
    }

    public void unassignAnnotator(Long datasetId, Long userId) {
        List<Assignment> pending = assignmentRepository.findPendingByUserAndDataset(userId, datasetId);
        for (Assignment a : pending) {
            Example sample = a.getExample();
            sample.setAssignedCount(Math.max(0, sample.getAssignedCount() - 1));
            exampleRepository.save(sample);
            assignmentRepository.delete(a);
        }
        log.info("Unassigned annotator {} from dataset {} (removed {} pending tasks)", userId, datasetId, pending.size());
    }

    // ---- Examples ----

    public int autoAssign(Long datasetId, List<Long> annotatorIds) {
        Dataset dataset = getDatasetById(datasetId);
        List<Example> allSamples = exampleRepository.findByDatasetId(datasetId);
        List<User> annotators = userRepository.findAllById(annotatorIds);

        if (annotators.isEmpty() || allSamples.isEmpty()) return 0;

        Collections.shuffle(allSamples);
        int assigned = 0;
        
        int nAnnotators = annotators.size();
        int baseChunkSize = allSamples.size() / nAnnotators;
        int remainder = allSamples.size() % nAnnotators;
        
        int startIndex = 0;

        for (int i = 0; i < nAnnotators; i++) {
            User annotator = annotators.get(i);
            int chunkSize = baseChunkSize + (i < remainder ? 1 : 0);
            
            for (int j = 0; j < chunkSize; j++) {
                Example sample = allSamples.get(startIndex + j);
                if (!assignmentRepository.existsByUserAndExample(annotator, sample)) {
                    Assignment a = Assignment.builder()
                            .user(annotator).example(sample).completed(false)
                            .deadline(LocalDateTime.now().plusDays(7))
                            .build();
                    assignmentRepository.save(a);
                    sample.setAssignedCount(sample.getAssignedCount() + 1);
                    exampleRepository.save(sample);
                    assigned++;
                }
            }
            startIndex += chunkSize;
        }
        log.info("Created {} assignments for dataset {}", assigned, datasetId);
        return assigned;
    }

    public long countExamples(Long datasetId) {
        return exampleRepository.countByDatasetId(datasetId);
    }

    public List<Example> getExamplesForDataset(Long datasetId) {
        return exampleRepository.findByDatasetId(datasetId);
    }

    public List<User> getAssignedAnnotators(Long datasetId) {
        return assignmentRepository.findAssignedUsersByDatasetId(datasetId);
    }

    // ---- Export ----

    public String exportToCsv(Long datasetId) {
        StringBuilder sb = new StringBuilder();
        sb.append("id,text1,text2,category,annotator,annotated_at\n");

        List<Example> samples = exampleRepository.findByDataset(getDatasetById(datasetId));
        for (Example ts : samples) {
            // handled in annotation export – just skeleton here
            sb.append(csvEscape(ts.getExternalId())).append(",")
              .append(csvEscape(!ts.getTexts().isEmpty() ? ts.getTexts().get(0) : "")).append(",")
              .append(csvEscape(ts.getTexts().size() > 1 ? ts.getTexts().get(1) : "")).append(",,,\n");
        }
        return sb.toString();
    }

    // ---- Helpers ----

    private String getValue(String[] row, Map<String, Integer> colMap, String... keys) {
        for (String key : keys) {
            Integer idx = colMap.get(key);
            if (idx != null && idx < row.length) {
                String val = row[idx].trim();
                return val.isEmpty() ? null : val;
            }
        }
        return null;
    }

    private String getJsonField(JsonNode node, String... keys) {
        for (String key : keys) {
            if (node.has(key) && !node.get(key).isNull()) return node.get(key).asText().trim();
        }
        return null;
    }

    private String csvEscape(String val) {
        if (val == null) return "";
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }
}
