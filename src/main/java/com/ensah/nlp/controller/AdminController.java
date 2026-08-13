package com.ensah.nlp.controller;

import com.ensah.nlp.entity.*;
import com.ensah.nlp.repository.*;
import com.ensah.nlp.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final DatasetService datasetService;
    private final AnnotationService annotationService;
    private final AgreementMetricsService agreementMetricsService;
    private final TrainingService trainingService;
    private final AnnotationRepository annotationRepository;
    private final AssignmentRepository assignmentRepository;
    private final TrainingHistoryRepository trainingHistoryRepository;

    // ==================== DASHBOARD ====================

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<User> annotators = userService.getAllAnnotators();
        List<Dataset> datasets = datasetService.getAllDatasets();

        long totalAnnotations = annotationRepository.count();
        long totalUsers = annotators.size();
        long spammers = annotators.stream().filter(User::isSpammer).count();

        model.addAttribute("annotators", annotators);
        model.addAttribute("datasets", datasets);
        model.addAttribute("totalAnnotations", totalAnnotations);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("spammerCount", spammers);
        model.addAttribute("trainingHistories", trainingService.getAllHistories());
        return "admin/dashboard";
    }

    // ==================== USERS ====================

    @GetMapping("/users")
    public String userList(Model model) {
        model.addAttribute("users", userService.getAllAnnotators());
        return "admin/users";
    }

    @GetMapping("/users/new")
    public String newUserForm(Model model) {
        model.addAttribute("editMode", false);
        return "admin/user-form";
    }

    @PostMapping("/users/new")
    public String createUser(@RequestParam String firstName,
                              @RequestParam String lastName,
                              @RequestParam String username,
                              @RequestParam String email,
                              @RequestParam String password,
                              RedirectAttributes ra) {
        try {
            userService.createUser(firstName, lastName, username, email, password, User.Role.ANNOTATOR);
            ra.addFlashAttribute("success", "User " + username + " created successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/users/{id}/edit")
    public String editUserForm(@PathVariable Long id, Model model) {
        model.addAttribute("user", userService.getUserById(id));
        model.addAttribute("editMode", true);
        return "admin/user-form";
    }

    @PostMapping("/users/{id}/edit")
    public String updateUser(@PathVariable Long id,
                              @RequestParam String firstName,
                              @RequestParam String lastName,
                              @RequestParam String username,
                              @RequestParam String email,
                              @RequestParam(required = false) String password,
                              @RequestParam(required = false) boolean enabled,
                              RedirectAttributes ra) {
        try {
            userService.updateUser(id, firstName, lastName, username, email, password, enabled);
            ra.addFlashAttribute("success", "User updated.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id, RedirectAttributes ra) {
        userService.deleteUser(id);
        ra.addFlashAttribute("success", "User deleted.");
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/clear-spam")
    public String clearSpam(@PathVariable Long id, RedirectAttributes ra) {
        userService.clearSpamFlag(id);
        ra.addFlashAttribute("success", "Spam flag cleared.");
        return "redirect:/admin/users";
    }

    // ==================== DATASETS ====================

    @GetMapping("/datasets")
    public String datasetList(Model model) {
        List<Dataset> datasets = datasetService.getAllDatasets();
        Map<Long, Long> annotationCounts = new HashMap<>();
        Map<Long, Long> sampleCounts = new HashMap<>();
        Map<Long, Integer> progressMap = new HashMap<>();
        for (Dataset d : datasets) {
            long total = datasetService.countExamples(d.getId());
            long annotated = annotationRepository.countAnnotatedExamplesByDatasetId(d.getId());
            annotationCounts.put(d.getId(), annotationService.countAnnotationsByDataset(d.getId()));
            sampleCounts.put(d.getId(), total);
            progressMap.put(d.getId(), total > 0 ? (int) (annotated * 100 / total) : 0);
        }
        model.addAttribute("datasets", datasets);
        model.addAttribute("annotationCounts", annotationCounts);
        model.addAttribute("sampleCounts", sampleCounts);
        model.addAttribute("progressMap", progressMap);
        model.addAttribute("taskTypes", Dataset.TaskType.values());
        return "admin/datasets";
    }

    @GetMapping("/datasets/new")
    public String newDatasetForm(Model model) {
        model.addAttribute("taskTypes", Dataset.TaskType.values());
        return "admin/dataset-form";
    }

    @PostMapping("/datasets/new")
    public String createDataset(@RequestParam String name,
                                 @RequestParam String description,
                                 @RequestParam Dataset.TaskType taskType,
                                 @RequestParam(required = false) List<String> categoryNames,
                                 @RequestParam(required = false) List<String> categoryColors,
                                 RedirectAttributes ra) {
        Dataset dataset = datasetService.createDataset(name, description, taskType);
        if (categoryNames != null && !categoryNames.isEmpty()) {
            datasetService.setCategories(dataset.getId(), categoryNames, categoryColors);
        }
        ra.addFlashAttribute("success", "Dataset created.");
        return "redirect:/admin/datasets/" + dataset.getId();
    }

    @GetMapping("/datasets/{id}")
    public String datasetDetail(@PathVariable Long id, Model model) {
        Dataset dataset = datasetService.getDatasetById(id);
        List<Category> categories = datasetService.getCategoriesForDataset(id);
        long sampleCount = datasetService.countExamples(id);
        long annotationCount = annotationService.countAnnotationsByDataset(id);
        double kappa = agreementMetricsService.computeFleissKappa(id);

        model.addAttribute("dataset", dataset);
        model.addAttribute("categories", categories);
        model.addAttribute("sampleCount", sampleCount);
        model.addAttribute("annotationCount", annotationCount);
        model.addAttribute("kappa", Double.isNaN(kappa) ? null : kappa);
        model.addAttribute("kappaInterpretation", agreementMetricsService.interpretKappa(kappa));
        model.addAttribute("annotators", userService.getAllAnnotators());
        model.addAttribute("assignedAnnotators", datasetService.getAssignedAnnotators(id));
        model.addAttribute("examples", datasetService.getExamplesForDataset(id));
        model.addAttribute("trainingHistories", trainingService.getHistoriesForDataset(id));
        
        List<Object[]> userAnnCounts = annotationRepository.getAnnotationCountByUserForDataset(id);
        Map<Long, Long> userAnnotationCountsMap = new HashMap<>();
        for (Object[] row : userAnnCounts) {
            userAnnotationCountsMap.put((Long) row[0], (Long) row[1]);
        }
        model.addAttribute("userAnnotationCounts", userAnnotationCountsMap);

        List<Object[]> userAssCounts = assignmentRepository.getAssignmentCountByUserForDataset(id);
        Map<Long, Long> userAssignmentCountsMap = new HashMap<>();
        for (Object[] row : userAssCounts) {
            userAssignmentCountsMap.put((Long) row[0], (Long) row[1]);
        }
        model.addAttribute("userAssignmentCounts", userAssignmentCountsMap);

        return "admin/dataset-detail";
    }

    @PostMapping("/datasets/{id}/delete")
    public String deleteDataset(@PathVariable Long id, RedirectAttributes ra) {
        datasetService.deleteDataset(id);
        ra.addFlashAttribute("success", "Dataset deleted.");
        return "redirect:/admin/datasets";
    }

    @PostMapping("/datasets/{id}/unassign")
    public String unassignAnnotator(@PathVariable Long id, @RequestParam Long userId, RedirectAttributes ra) {
        datasetService.unassignAnnotator(id, userId);
        ra.addFlashAttribute("success", "Annotator unassigned (pending tasks removed).");
        return "redirect:/admin/datasets/" + id;
    }

    // ==================== IMPORT ====================

    @PostMapping("/datasets/{id}/import")
    public String importData(@PathVariable Long id,
                              @RequestParam MultipartFile file,
                              RedirectAttributes ra) {
        try {
            String filename = file.getOriginalFilename();
            int count;
            if (filename != null && filename.endsWith(".json")) {
                count = datasetService.importFromJson(id, file);
            } else {
                count = datasetService.importFromCsv(id, file);
            }
            ra.addFlashAttribute("success", count + " text samples imported.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Import failed: " + e.getMessage());
        }
        return "redirect:/admin/datasets/" + id;
    }

    // ==================== ASSIGN ====================

    @PostMapping("/datasets/{id}/assign")
    public String assignTexts(@PathVariable Long id,
                               @RequestParam List<Long> annotatorIds,
                               RedirectAttributes ra) {
        try {
            int count = datasetService.autoAssign(id, annotatorIds);
            ra.addFlashAttribute("success", count + " assignments created.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Assignment failed: " + e.getMessage());
        }
        return "redirect:/admin/datasets/" + id;
    }

    // ==================== SPAM DETECTION ====================

    @PostMapping("/datasets/{id}/detect-spam")
    public String detectSpam(@PathVariable Long id, RedirectAttributes ra) {
        Map<Long, Double> scores = agreementMetricsService.detectSpammers(id);
        int flagged = 0;
        for (Map.Entry<Long, Double> entry : scores.entrySet()) {
            if (entry.getValue() > 0.7) {
                userService.flagAsSpammer(entry.getKey(), entry.getValue());
                flagged++;
            }
        }
        ra.addFlashAttribute("success", "Spam detection done. " + flagged + " spammer(s) flagged.");
        return "redirect:/admin/datasets/" + id;
    }

    // ==================== EXPORT ====================

    @GetMapping("/datasets/{id}/export/csv")
    public ResponseEntity<byte[]> exportCsv(@PathVariable Long id) {
        String csv = annotationService.exportToCsv(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=annotations_" + id + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.getBytes());
    }

    @GetMapping("/datasets/{id}/export/json")
    public ResponseEntity<byte[]> exportJson(@PathVariable Long id) throws Exception {
        String json = annotationService.exportToJson(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=annotations_" + id + ".json")
                .contentType(MediaType.APPLICATION_JSON)
                .body(json.getBytes());
    }

    // ==================== TRAINING ====================

    @PostMapping("/datasets/{id}/train")
    public String launchTraining(@PathVariable Long id,
                                  @RequestParam(defaultValue = "TRAIN") String scriptType,
                                  @RequestParam(required = false) String model,
                                  @RequestParam(required = false, defaultValue = "10") int epochs,
                                  @AuthenticationPrincipal User currentUser,
                                  RedirectAttributes ra) {
        Dataset dataset = datasetService.getDatasetById(id);
        Map<String, String> params = new HashMap<>();
        if (model != null && !model.isBlank()) params.put("model", model);
        params.put("epochs", String.valueOf(epochs));

        TrainingHistory history = trainingService.initTraining(dataset, currentUser, scriptType,
                "model=" + model + ", epochs=" + epochs);
        trainingService.runTrainingAsync(history.getId(), id, scriptType, params);

        ra.addFlashAttribute("success", "Training launched (ID: " + history.getId() + "). Results will appear shortly.");
        return "redirect:/admin/datasets/" + id;
    }

    @GetMapping("/training/{id}")
    @ResponseBody
    public Map<String, Object> getTrainingStatus(@PathVariable Long id) {
        return trainingHistoryRepository.findById(id)
                .map(h -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("status", h.getStatus());
                    result.put("logs", h.getLogs());
                    result.put("accuracy", h.getAccuracy());
                    result.put("f1Score", h.getF1Score());
                    result.put("finishedAt", h.getFinishedAt());
                    return result;
                }).orElse(Collections.emptyMap());
    }
}
