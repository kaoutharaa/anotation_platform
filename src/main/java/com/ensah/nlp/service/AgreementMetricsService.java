package com.ensah.nlp.service;

import com.ensah.nlp.entity.Annotation;
import com.ensah.nlp.entity.Category;
import com.ensah.nlp.entity.User;
import com.ensah.nlp.repository.AnnotationRepository;
import com.ensah.nlp.repository.CategoryRepository;
import com.ensah.nlp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class AgreementMetricsService {

    private final AnnotationRepository annotationRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Value("${app.spam.min-annotations-for-detection:10}")
    private int minAnnotationsForDetection;

    @Value("${app.spam.entropy-threshold:0.5}")
    private double entropyThreshold;

    @Value("${app.spam.speed-threshold-seconds:3}")
    private long speedThresholdSeconds;

    /**
     * Fleiss' Kappa for a dataset.
     * Returns kappa value in [-1, 1], or NaN if not computable.
     */
    public double computeFleissKappa(Long datasetId) {
        List<Annotation> annotations = annotationRepository.findByDatasetId(datasetId);
        if (annotations.isEmpty()) return Double.NaN;

        List<Category> categories = new ArrayList<>();
        // collect unique category names
        Map<String, Integer> catIndex = new LinkedHashMap<>();
        for (Annotation a : annotations) {
            catIndex.putIfAbsent(a.getCategory().getName(), catIndex.size());
        }
        int k = catIndex.size();
        if (k < 2) return 1.0; // trivial

        // Group by text sample
        Map<Long, Map<String, Integer>> sampleCatCount = new LinkedHashMap<>();
        for (Annotation a : annotations) {
            Long sampleId = a.getExample().getId();
            String catName = a.getCategory().getName();
            sampleCatCount.computeIfAbsent(sampleId, x -> new HashMap<>())
                          .merge(catName, 1, Integer::sum);
        }

        int N = sampleCatCount.size(); // number of subjects
        if (N == 0) return Double.NaN;

        // Compute n_ij matrix: for each item i, count of raters assigning category j
        int[][] nij = new int[N][k];
        int[] ni = new int[N]; // total raters per item
        int i = 0;
        for (Map<String, Integer> catCounts : sampleCatCount.values()) {
            for (Map.Entry<String, Integer> entry : catCounts.entrySet()) {
                int j = catIndex.get(entry.getKey());
                nij[i][j] = entry.getValue();
                ni[i] += entry.getValue();
            }
            i++;
        }

        // Fleiss' Kappa
        // P_i = (1/(n*(n-1))) * sum_j(n_ij*(n_ij-1))
        double[] Pi = new double[N];
        for (int ii = 0; ii < N; ii++) {
            int n = ni[ii];
            if (n <= 1) { Pi[ii] = 0; continue; }
            double sum = 0;
            for (int j = 0; j < k; j++) sum += nij[ii][j] * (nij[ii][j] - 1);
            Pi[ii] = sum / (n * (n - 1));
        }

        // Pbar = mean of Pi
        double Pbar = Arrays.stream(Pi).average().orElse(0);

        // p_j = (1/(N*n)) * sum_i(n_ij)  but n varies per item, use total annotations
        long totalAnnotations = annotations.size();
        double[] pj = new double[k];
        for (int ii = 0; ii < N; ii++) {
            for (int j = 0; j < k; j++) pj[j] += nij[ii][j];
        }
        for (int j = 0; j < k; j++) pj[j] /= totalAnnotations;

        // PeBar = sum_j(pj^2)
        double PeBar = 0;
        for (double p : pj) PeBar += p * p;

        if (Math.abs(1 - PeBar) < 1e-10) return Double.NaN;
        double kappa = (Pbar - PeBar) / (1 - PeBar);
        log.debug("Fleiss Kappa for dataset {}: {}", datasetId, kappa);
        return Math.round(kappa * 10000.0) / 10000.0;
    }

    /**
     * Detects spammers based on:
     *  1. Near-uniform category distribution (high entropy relative to expected)
     *  2. Suspiciously fast annotations
     *
     * Returns map of userId -> spamScore (0-1)
     */
    public Map<Long, Double> detectSpammers(Long datasetId) {
        List<Annotation> annotations = annotationRepository.findByDatasetId(datasetId);
        if (annotations.isEmpty()) return Collections.emptyMap();

        // Group by user
        Map<Long, List<Annotation>> byUser = new HashMap<>();
        for (Annotation a : annotations) {
            byUser.computeIfAbsent(a.getUser().getId(), x -> new ArrayList<>()).add(a);
        }

        Map<Long, Double> spamScores = new HashMap<>();

        for (Map.Entry<Long, List<Annotation>> entry : byUser.entrySet()) {
            Long userId = entry.getKey();
            List<Annotation> userAnnotations = entry.getValue();

            if (userAnnotations.size() < minAnnotationsForDetection) continue;

            // 1. Entropy score
            Map<String, Integer> catFreq = new HashMap<>();
            for (Annotation a : userAnnotations) {
                catFreq.merge(a.getCategory().getName(), 1, Integer::sum);
            }
            double entropy = 0;
            int total = userAnnotations.size();
            for (int freq : catFreq.values()) {
                double p = (double) freq / total;
                if (p > 0) entropy -= p * Math.log(p) / Math.log(2);
            }
            int numCats = catFreq.size();
            double maxEntropy = numCats > 1 ? Math.log(numCats) / Math.log(2) : 1;
            double normalizedEntropy = maxEntropy > 0 ? entropy / maxEntropy : 0;

            // 2. Speed score (fraction of very fast annotations)
            long fastCount = userAnnotations.stream()
                    .filter(a -> a.getDurationSeconds() != null
                              && a.getDurationSeconds() <= speedThresholdSeconds)
                    .count();
            double speedScore = (double) fastCount / total;

            // Combined spam score
            double spamScore = 0.6 * normalizedEntropy + 0.4 * speedScore;
            spamScores.put(userId, Math.round(spamScore * 10000.0) / 10000.0);
        }

        return spamScores;
    }

    public String interpretKappa(double kappa) {
        if (Double.isNaN(kappa)) return "Not enough data";
        if (kappa < 0) return "Poor agreement (worse than chance)";
        if (kappa < 0.20) return "Slight agreement";
        if (kappa < 0.40) return "Fair agreement";
        if (kappa < 0.60) return "Moderate agreement";
        if (kappa < 0.80) return "Substantial agreement";
        return "Almost perfect agreement";
    }
}
