package com.university.supervision.controller.examiner;

import com.university.supervision.dto.WorkflowDtos.ExaminerAssignmentDto;
import com.university.supervision.entity.Examiner;
import com.university.supervision.entity.Project;
import com.university.supervision.enums.EvaluatorType;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.ProjectRepository;
import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.service.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/examiner")
@PreAuthorize("hasRole('EXAMINER')")
public class ExaminerController {

    private final ExaminerDefenseService examinerDefenseService;
    private final DocumentStorageService documentStorageService;
    private final ProposalService proposalService;
    private final EvaluationReportService evaluationReportService;
    private final ProjectRepository projectRepository;
    private final DtoMapper dtoMapper;

    public ExaminerController(ExaminerDefenseService examinerDefenseService,
                              DocumentStorageService documentStorageService,
                              ProposalService proposalService,
                              EvaluationReportService evaluationReportService,
                              ProjectRepository projectRepository,
                              DtoMapper dtoMapper) {
        this.examinerDefenseService = examinerDefenseService;
        this.documentStorageService = documentStorageService;
        this.proposalService = proposalService;
        this.evaluationReportService = evaluationReportService;
        this.projectRepository = projectRepository;
        this.dtoMapper = dtoMapper;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Examiner examiner = examinerDefenseService.getExaminerByUserId(user.getUserId());
        List<ExaminerAssignmentDto> assignments = examinerDefenseService.getExaminerAssignedProjects(examiner.getId());
        var defenses = examinerDefenseService.getExaminerDefenses(examiner.getId());
        var submitted = evaluationReportService.getEvaluatorOwnEvaluations(user.getUserId());

        model.addAttribute("examiner", examiner);
        model.addAttribute("assignments", assignments);
        model.addAttribute("defenses", defenses);
        model.addAttribute("submittedEvaluationsCount", submitted.size());
        model.addAttribute("pendingEvaluationsCount", Math.max(0, assignments.size() - submitted.size()));
        model.addAttribute("pageTitle", "Examiner Portal");
        model.addAttribute("pageSubtitle", examiner.getAcademicRank() + " · " + examiner.getSpecialization());
        return "examiner/dashboard";
    }

    @GetMapping("/projects")
    public String projects(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Examiner examiner = examinerDefenseService.getExaminerByUserId(user.getUserId());
        List<ExaminerAssignmentDto> assignments = examinerDefenseService.getExaminerAssignedProjects(examiner.getId());
        Map<Long, com.university.supervision.dto.ProjectDto> projectDetails = new HashMap<>();
        Map<Long, List<com.university.supervision.dto.WorkflowDtos.DocumentDto>> docsByProject = new HashMap<>();
        Map<Long, List<com.university.supervision.dto.ProposalForm.ProposalDto>> proposalsByProject = new HashMap<>();
        for (ExaminerAssignmentDto a : assignments) {
            Project p = projectRepository.findById(a.projectId())
                    .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
            projectDetails.put(a.projectId(), dtoMapper.toProjectDto(p));
            docsByProject.put(a.projectId(), documentStorageService.getProjectDocuments(a.projectId()));
            proposalsByProject.put(a.projectId(), proposalService.getProjectProposals(a.projectId()));
        }
        model.addAttribute("assignments", assignments);
        model.addAttribute("projectDetails", projectDetails);
        model.addAttribute("docsByProject", docsByProject);
        model.addAttribute("proposalsByProject", proposalsByProject);
        model.addAttribute("pageTitle", "Assigned Examination Projects");
        model.addAttribute("pageSubtitle", "Access authorized project documentation, approved proposals, and reports");
        return "examiner/projects";
    }

    @GetMapping("/defenses")
    public String defenses(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Examiner examiner = examinerDefenseService.getExaminerByUserId(user.getUserId());
        model.addAttribute("defenses", examinerDefenseService.getExaminerDefenses(examiner.getId()));
        model.addAttribute("pageTitle", "Examination Defense Schedule");
        model.addAttribute("pageSubtitle", "Upcoming defense panels, rooms, modes, and instructions");
        return "examiner/defenses";
    }

    @GetMapping("/evaluations")
    public String evaluations(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Examiner examiner = examinerDefenseService.getExaminerByUserId(user.getUserId());
        List<ExaminerAssignmentDto> assignments = examinerDefenseService.getExaminerAssignedProjects(examiner.getId());
        Map<Long, List<com.university.supervision.entity.EvaluationCriteria>> criteriaByProject = new HashMap<>();
        for (ExaminerAssignmentDto a : assignments) {
            Project p = projectRepository.findById(a.projectId()).orElseThrow();
            criteriaByProject.put(a.projectId(), evaluationReportService.getDepartmentCriteria(p.getDepartment().getId()));
        }
        model.addAttribute("assignments", assignments);
        model.addAttribute("criteriaByProject", criteriaByProject);
        model.addAttribute("submittedEvaluations", evaluationReportService.getEvaluatorOwnEvaluations(user.getUserId()));
        model.addAttribute("pageTitle", "Defense Evaluations & Scoring");
        model.addAttribute("pageSubtitle", "Score assigned projects across weighted departmental rubric criteria");
        return "examiner/evaluations";
    }

    @PostMapping("/evaluations/{projectId}")
    public String submitEvaluation(@PathVariable Long projectId,
                                   @RequestParam Map<String, String> allParams,
                                   @RequestParam(required = false) String comments,
                                   @RequestParam(required = false) String recommendation,
                                   @AuthenticationPrincipal CustomUserDetails user,
                                   RedirectAttributes ra) {
        Map<Long, Double> scores = new HashMap<>();
        Map<Long, String> remarks = new HashMap<>();
        allParams.forEach((k, v) -> {
            if (k.startsWith("score_") && v != null && !v.isBlank()) {
                scores.put(Long.parseLong(k.substring("score_".length())), Double.parseDouble(v));
            } else if (k.startsWith("remark_")) {
                remarks.put(Long.parseLong(k.substring("remark_".length())), v);
            }
        });
        evaluationReportService.submitEvaluation(projectId, user.getUserId(), EvaluatorType.EXAMINER,
                scores, remarks, comments, recommendation);
        ra.addFlashAttribute("successMessage", "Examiner evaluation recorded successfully.");
        return "redirect:/examiner/evaluations";
    }
}
