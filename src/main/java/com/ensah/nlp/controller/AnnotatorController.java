package com.ensah.nlp.controller;

import com.ensah.nlp.entity.*;
import com.ensah.nlp.service.AnnotationService;
import com.ensah.nlp.service.DatasetService;
import com.ensah.nlp.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/annotator")
@RequiredArgsConstructor
public class AnnotatorController {

    private final AnnotationService annotationService;
    private final DatasetService datasetService;
    private final UserService userService;
    private final com.ensah.nlp.repository.AssignmentRepository assignmentRepository;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal User user, Model model) {
        Map<String, Object> stats = annotationService.getAnnotatorStats(user.getId());
        List<Object[]> summaries = assignmentRepository.getDatasetSummariesForUser(user.getId());
        
        List<Map<String, Object>> datasetTasks = new ArrayList<>();
        for (Object[] row : summaries) {
            Map<String, Object> map = new HashMap<>();
            Long dsId = (Long) row[0];
            long total = (long) row[2];
            long completed = (long) row[3];
            map.put("id", dsId);
            map.put("name", row[1]);
            map.put("total", total);
            map.put("completed", completed);
            map.put("progress", total > 0 ? (completed * 100 / total) : 0);
            map.put("deadline", row[4]);
            
            // Find first pending assignment for this dataset
            List<Assignment> pending = assignmentRepository.findPendingByUserAndDataset(user.getId(), dsId);
            map.put("firstTaskId", pending.isEmpty() ? null : pending.get(0).getId());
            datasetTasks.add(map);
        }

        model.addAttribute("stats", stats);
        model.addAttribute("datasetTasks", datasetTasks);
        model.addAttribute("user", user);
        return "annotator/dashboard";
    }

    @GetMapping("/annotate/{assignmentId}")
    public String annotateForm(@PathVariable Long assignmentId,
                                @AuthenticationPrincipal User user,
                                Model model) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));
        if (!assignment.getUser().getId().equals(user.getId())) throw new SecurityException("Unauthorized");

        Long datasetId = assignment.getExample().getDataset().getId();
        List<Assignment> datasetAssignments = assignmentRepository.findDatasetAssignmentsForUser(user, datasetId);

        Example example = assignment.getExample();
        List<Category> categories = datasetService.getCategoriesForDataset(datasetId);

        // Check existing annotation
        annotationService.getAnnotation(user.getId(), example.getId())
                .ifPresent(a -> model.addAttribute("existingAnnotation", a));

        // Navigation: find index in dataset assignments list
        int currentIdx = datasetAssignments.indexOf(assignment);
        Assignment prevAssignment = currentIdx > 0 ? datasetAssignments.get(currentIdx - 1) : null;
        Assignment nextAssignment = currentIdx < datasetAssignments.size() - 1 ? datasetAssignments.get(currentIdx + 1) : null;

        model.addAttribute("assignment", assignment);
        model.addAttribute("example", example);
        model.addAttribute("categories", categories);
        model.addAttribute("prevAssignment", prevAssignment);
        model.addAttribute("nextAssignment", nextAssignment);
        model.addAttribute("currentIndex", currentIdx + 1);
        model.addAttribute("totalTasks", datasetAssignments.size());
        return "annotator/annotate";
    }

    @PostMapping("/annotate/{assignmentId}")
    public String saveAnnotation(@PathVariable Long assignmentId,
                                  @RequestParam Long categoryId,
                                  @RequestParam(required = false, defaultValue = "0") Long duration,
                                  @AuthenticationPrincipal User user,
                                  RedirectAttributes ra) {
        Assignment assignment = assignmentRepository.findById(assignmentId).orElseThrow();
        if (!assignment.getUser().getId().equals(user.getId())) throw new SecurityException("Unauthorized");

        annotationService.saveAnnotation(user.getId(), assignment.getExample().getId(),
                categoryId, duration);

        Long datasetId = assignment.getExample().getDataset().getId();
        List<Assignment> datasetAssignments = assignmentRepository.findDatasetAssignmentsForUser(user, datasetId);

        // Navigate to next
        int currentIdx = datasetAssignments.indexOf(assignment);
        if (currentIdx < datasetAssignments.size() - 1) {
            Assignment next = datasetAssignments.get(currentIdx + 1);
            return "redirect:/annotator/annotate/" + next.getId();
        }
        ra.addFlashAttribute("success", "All done! Great work.");
        return "redirect:/annotator/dashboard";
    }

    @GetMapping("/stats")
    public String myStats(@AuthenticationPrincipal User user, Model model) {
        Map<String, Object> stats = annotationService.getAnnotatorStats(user.getId());
        model.addAttribute("stats", stats);
        model.addAttribute("user", user);
        return "annotator/stats";
    }
}
