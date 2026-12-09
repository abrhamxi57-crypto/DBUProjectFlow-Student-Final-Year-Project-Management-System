package com.university.supervision.controller.department;

import com.university.supervision.dto.AdvisorWorkloadDto;
import com.university.supervision.dto.ProjectDto;
import com.university.supervision.enums.*;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.service.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/department")
@PreAuthorize("hasRole('DEPARTMENT_HEAD')")
public class DepartmentController {

    private final DepartmentRepository departmentRepository;
    private final StudentRepository studentRepository;
    private final ProjectTeamRepository teamRepository;
    private final ProjectRepository projectRepository;
    private final TeamService teamService;
    private final ProposalService proposalService;
    private final AdvisorService advisorService;
    private final MeetingService meetingService;
    private final MilestoneService milestoneService;
    private final PlagiarismService plagiarismService;
    private final ExaminerDefenseService examinerDefenseService;
    private final EvaluationReportService evaluationReportService;
    private final DocumentStorageService documentStorageService;
    private final DtoMapper dtoMapper;

    public DepartmentController(DepartmentRepository departmentRepository,
                                StudentRepository studentRepository,
                                ProjectTeamRepository teamRepository,
                                ProjectRepository projectRepository,
                                TeamService teamService,
                                ProposalService proposalService,
                                AdvisorService advisorService,
                                MeetingService meetingService,
                                MilestoneService milestoneService,
                                PlagiarismService plagiarismService,
                                ExaminerDefenseService examinerDefenseService,
                                EvaluationReportService evaluationReportService,
                                DocumentStorageService documentStorageService,
                                DtoMapper dtoMapper) {
        this.departmentRepository = departmentRepository;
        this.studentRepository = studentRepository;
        this.teamRepository = teamRepository;
        this.projectRepository = projectRepository;
        this.teamService = teamService;
        this.proposalService = proposalService;
        this.advisorService = advisorService;
        this.meetingService = meetingService;
        this.milestoneService = milestoneService;
        this.plagiarismService = plagiarismService;
        this.examinerDefenseService = examinerDefenseService;
        this.evaluationReportService = evaluationReportService;
        this.documentStorageService = documentStorageService;
        this.dtoMapper = dtoMapper;
    }

    private Long resolveDeptId(CustomUserDetails user) {
        if (user.getDepartmentId() != null) return user.getDepartmentId();
        return departmentRepository.findAllByOrderByNameAsc().get(0).getId();
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long deptId = resolveDeptId(user);
        List<ProjectDto> projects = projectRepository.findByDepartmentIdOrderByCreatedAtDesc(deptId)
                .stream().map(dtoMapper::toProjectDto).toList();
        List<AdvisorWorkloadDto> workloads = advisorService.getDepartmentAdvisorWorkloads(deptId);

        model.addAttribute("totalStudents", studentRepository.countByDepartmentId(deptId));
        model.addAttribute("totalTeams", teamRepository.countByDepartmentId(deptId));
        model.addAttribute("activeProjects", projectRepository.countByDepartmentIdAndStatus(deptId, ProjectStatus.ACTIVE_SUPERVISION));
        model.addAttribute("approvedProposals", proposalService.getDepartmentProposals(deptId).stream()
                .filter(p -> p.status() == ProposalStatus.APPROVED).count());
        model.addAttribute("pendingProposals", proposalService.getDepartmentProposals(deptId).stream()
                .filter(p -> p.status() == ProposalStatus.SUBMITTED || p.status() == ProposalStatus.UNDER_REVIEW).count());
        model.addAttribute("qualifiedCount", projectRepository.countByDepartmentIdAndQualificationStatus(deptId, QualificationStatus.QUALIFIED));
        model.addAttribute("notQualifiedCount", projectRepository.countByDepartmentIdAndQualificationStatus(deptId, QualificationStatus.NOT_QUALIFIED));
        model.addAttribute("overdueMilestones", milestoneService.getOverdueDepartmentMilestones(deptId));
        model.addAttribute("upcomingDefenses", examinerDefenseService.getDepartmentDefenses(deptId));
        model.addAttribute("workloads", workloads);
        model.addAttribute("projects", projects);

        // Chart data
        model.addAttribute("statusLabels", List.of("Proposal", "Supervision", "Defense Ready", "Defended", "Completed"));
        model.addAttribute("statusValues", List.of(
                projectRepository.countByDepartmentIdAndStatus(deptId, ProjectStatus.PROPOSAL_STAGE),
                projectRepository.countByDepartmentIdAndStatus(deptId, ProjectStatus.ACTIVE_SUPERVISION),
                projectRepository.countByDepartmentIdAndStatus(deptId, ProjectStatus.DEFENSE_READY),
                projectRepository.countByDepartmentIdAndStatus(deptId, ProjectStatus.DEFENDED),
                projectRepository.countByDepartmentIdAndStatus(deptId, ProjectStatus.COMPLETED)
        ));
        model.addAttribute("advisorLabels", workloads.stream().map(AdvisorWorkloadDto::getFullName).toList());
        model.addAttribute("advisorLoads", workloads.stream().map(AdvisorWorkloadDto::getCurrentAssignedTeams).toList());
        model.addAttribute("advisorCaps", workloads.stream().map(AdvisorWorkloadDto::getMaxTeamCapacity).toList());

        model.addAttribute("pageTitle", "Department Head Dashboard");
        model.addAttribute("pageSubtitle", user.getDepartmentName() + " · Final-year project governance and supervision overview");
        return "department/dashboard";
    }

    @GetMapping("/teams")
    public String teams(@AuthenticationPrincipal CustomUserDetails user,
                        @RequestParam(required = false) String q,
                        Model model) {
        Long deptId = resolveDeptId(user);
        var allTeams = teamService.getDepartmentTeams(deptId);
        if (q != null && !q.isBlank()) {
            String lower = q.toLowerCase();
            allTeams = allTeams.stream()
                    .filter(t -> t.teamName().toLowerCase().contains(lower) || t.teamCode().toLowerCase().contains(lower))
                    .toList();
        }
        model.addAttribute("teams", allTeams);
        model.addAttribute("students", studentRepository.findByDepartmentIdOrderByUserFullNameAsc(deptId));
        model.addAttribute("q", q);
        model.addAttribute("pageTitle", "Teams & Student Eligibility");
        model.addAttribute("pageSubtitle", "Review team formations, approve compositions, and verify final-year student eligibility");
        return "department/teams";
    }

    @PostMapping("/teams/{id}/decide")
    public String decideTeam(@PathVariable Long id,
                             @RequestParam TeamStatus decision,
                             @RequestParam(required = false) String remarks,
                             @RequestParam(defaultValue = "false") boolean allowException,
                             @AuthenticationPrincipal CustomUserDetails user,
                             RedirectAttributes ra) {
        teamService.departmentDecideTeam(id, decision, remarks, allowException,
                user.getUserId(), user.getUsername(), resolveDeptId(user));
        ra.addFlashAttribute("successMessage", "Team decision recorded (" + decision.name() + ").");
        return "redirect:/department/teams";
    }

    @GetMapping("/proposals")
    public String proposals(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long deptId = resolveDeptId(user);
        var proposals = proposalService.getDepartmentProposals(deptId);
        model.addAttribute("proposals", proposals);
        model.addAttribute("decisions", ProposalDecision.values());
        model.addAttribute("pageTitle", "Project Proposals");
        model.addAttribute("pageSubtitle", "Inspect submitted proposals, version history, and record departmental approvals");
        return "department/proposals";
    }

    @GetMapping("/proposals/{id}")
    public String proposalDetail(@PathVariable Long id, Model model) {
        model.addAttribute("proposal", proposalService.getProposal(id));
        model.addAttribute("versions", proposalService.getProposalVersions(id));
        model.addAttribute("reviews", proposalService.getProposalReviews(id));
        model.addAttribute("decisions", ProposalDecision.values());
        model.addAttribute("pageTitle", "Proposal Inspection");
        model.addAttribute("pageSubtitle", "Full proposal specification, review logs, and historical revisions");
        return "department/proposal-detail";
    }

    @PostMapping("/proposals/{id}/review")
    public String reviewProposal(@PathVariable Long id,
                                 @RequestParam ProposalDecision decision,
                                 @RequestParam String comments,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes ra) {
        proposalService.reviewProposal(id, decision, comments, user.getUserId());
        ra.addFlashAttribute("successMessage", "Proposal review recorded.");
        return "redirect:/department/proposals";
    }

    @GetMapping("/advisors")
    public String advisors(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long deptId = resolveDeptId(user);
        List<ProjectDto> projects = projectRepository.findByDepartmentIdOrderByCreatedAtDesc(deptId)
                .stream().map(dtoMapper::toProjectDto).toList();
        model.addAttribute("workloads", advisorService.getDepartmentAdvisorWorkloads(deptId));
        model.addAttribute("projects", projects);
        model.addAttribute("meetings", meetingService.getDepartmentMeetings(deptId));
        model.addAttribute("pageTitle", "Advisor Workload & Assignment");
        model.addAttribute("pageSubtitle", "Balance faculty supervision capacity, assign advisors, and monitor supervision meetings");
        return "department/advisors";
    }

    @PostMapping("/advisors/assign")
    public String assignAdvisor(@RequestParam Long projectId,
                                @RequestParam Long advisorId,
                                @RequestParam(required = false) String rationale,
                                @AuthenticationPrincipal CustomUserDetails user,
                                RedirectAttributes ra) {
        advisorService.assignAdvisorToProject(projectId, advisorId, rationale, user.getUserId(), resolveDeptId(user));
        ra.addFlashAttribute("successMessage", "Academic advisor assigned successfully.");
        return "redirect:/department/advisors";
    }

    @GetMapping("/plagiarism")
    public String plagiarism(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long deptId = resolveDeptId(user);
        model.addAttribute("checks", plagiarismService.getDepartmentChecks(deptId));
        model.addAttribute("projects", projectRepository.findByDepartmentIdOrderByCreatedAtDesc(deptId)
                .stream().map(dtoMapper::toProjectDto).toList());
        model.addAttribute("threshold", plagiarismService.getConfiguredThreshold());
        model.addAttribute("defaultProvider", plagiarismService.getDefaultProvider());
        model.addAttribute("statuses", PlagiarismStatus.values());
        model.addAttribute("pageTitle", "Plagiarism Verification Records");
        model.addAttribute("pageSubtitle", "Record manual institutional similarity checks against configurable thresholds");
        return "department/plagiarism";
    }

    @PostMapping("/plagiarism")
    public String recordPlagiarism(@RequestParam Long projectId,
                                   @RequestParam Double similarityPercentage,
                                   @RequestParam(required = false) String provider,
                                   @RequestParam(required = false) String reportReference,
                                   @RequestParam(required = false) String reviewerComments,
                                   @RequestParam(required = false) PlagiarismStatus status,
                                   @RequestParam(required = false) MultipartFile reportFile,
                                   @AuthenticationPrincipal CustomUserDetails user,
                                   RedirectAttributes ra) {
        plagiarismService.recordCheck(projectId, null, similarityPercentage, provider, reportReference,
                reviewerComments, status, reportFile, user.getUserId(), resolveDeptId(user));
        ra.addFlashAttribute("successMessage", "Plagiarism check record saved.");
        return "redirect:/department/plagiarism";
    }

    @GetMapping("/examiners")
    public String examiners(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long deptId = resolveDeptId(user);
        List<ProjectDto> projects = projectRepository.findByDepartmentIdOrderByCreatedAtDesc(deptId)
                .stream().map(dtoMapper::toProjectDto).toList();
        var examiners = examinerDefenseService.getAvailableExaminers();
        Map<Long, List<com.university.supervision.dto.WorkflowDtos.ExaminerAssignmentDto>> assignmentsByProject = new HashMap<>();
        for (ProjectDto p : projects) {
            assignmentsByProject.put(p.id(), examinerDefenseService.getProjectExaminersConfidential(p.id()));
        }
        Map<Long, Long> examinerWorkloads = new HashMap<>();
        for (var ex : examiners) {
            examinerWorkloads.put(ex.getId(), examinerDefenseService.getExaminerWorkload(ex.getId()));
        }
        model.addAttribute("projects", projects);
        model.addAttribute("examiners", examiners);
        model.addAttribute("examinerWorkloads", examinerWorkloads);
        model.addAttribute("assignmentsByProject", assignmentsByProject);
        model.addAttribute("examinerRoles", ExaminerRole.values());
        model.addAttribute("pageTitle", "Confidential Examiner Management");
        model.addAttribute("pageSubtitle", "Assign internal and external examiners confidentially (hidden from student accounts)");
        return "department/examiners";
    }

    @PostMapping("/examiners/assign")
    public String assignExaminer(@RequestParam Long projectId,
                                 @RequestParam Long examinerId,
                                 @RequestParam ExaminerRole examinerRole,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes ra) {
        examinerDefenseService.assignExaminer(projectId, examinerId, examinerRole, user.getUserId(), resolveDeptId(user));
        ra.addFlashAttribute("successMessage", "Examiner assigned confidentially and logged.");
        return "redirect:/department/examiners";
    }

    @PostMapping("/examiners/assignments/{id}/remove")
    public String removeExaminer(@PathVariable Long id,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes ra) {
        examinerDefenseService.removeExaminerAssignment(id, user.getUserId(), user.getUsername(), resolveDeptId(user));
        ra.addFlashAttribute("successMessage", "Examiner assignment removed.");
        return "redirect:/department/examiners";
    }

    @GetMapping("/defenses")
    public String defenses(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long deptId = resolveDeptId(user);
        model.addAttribute("defenses", examinerDefenseService.getDepartmentDefenses(deptId));
        model.addAttribute("projects", projectRepository.findByDepartmentIdOrderByCreatedAtDesc(deptId)
                .stream().map(dtoMapper::toProjectDto).toList());
        model.addAttribute("rooms", examinerDefenseService.getActiveRooms());
        model.addAttribute("allRooms", examinerDefenseService.getAllRooms());
        model.addAttribute("modes", DefenseMode.values());
        model.addAttribute("statuses", DefenseStatus.values());
        model.addAttribute("pageTitle", "Defense Scheduling & Rooms");
        model.addAttribute("pageSubtitle", "Schedule qualified projects with automated room and examiner conflict detection");
        return "department/defenses";
    }

    @PostMapping("/defenses/schedule")
    public String scheduleDefense(@RequestParam Long projectId,
                                  @RequestParam(required = false) Long roomId,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate defenseDate,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
                                  @RequestParam DefenseMode defenseMode,
                                  @RequestParam(required = false) String onlineMeetingUrl,
                                  @RequestParam(required = false) String instructions,
                                  @AuthenticationPrincipal CustomUserDetails user,
                                  RedirectAttributes ra) {
        examinerDefenseService.scheduleDefense(projectId, roomId, defenseDate, startTime, endTime,
                defenseMode, onlineMeetingUrl, instructions, user.getUserId(), resolveDeptId(user));
        ra.addFlashAttribute("successMessage", "Defense session scheduled successfully.");
        return "redirect:/department/defenses";
    }

    @PostMapping("/defenses/{id}/outcome")
    public String updateDefenseOutcome(@PathVariable Long id,
                                       @RequestParam DefenseStatus status,
                                       @RequestParam(required = false) String attendanceSummary,
                                       @AuthenticationPrincipal CustomUserDetails user,
                                       RedirectAttributes ra) {
        examinerDefenseService.updateDefenseOutcome(id, status, attendanceSummary, user.getUserId(), user.getUsername());
        ra.addFlashAttribute("successMessage", "Defense session updated.");
        return "redirect:/department/defenses";
    }

    @PostMapping("/rooms")
    public String createRoom(@RequestParam String building,
                             @RequestParam String roomNumber,
                             @RequestParam Integer capacity,
                             @RequestParam(required = false) String equipment,
                             @AuthenticationPrincipal CustomUserDetails user,
                             RedirectAttributes ra) {
        examinerDefenseService.createRoom(resolveDeptId(user), building, roomNumber, capacity, equipment,
                user.getUserId(), user.getUsername());
        ra.addFlashAttribute("successMessage", "Defense room added.");
        return "redirect:/department/defenses";
    }

    @GetMapping("/evaluations")
    public String evaluations(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long deptId = resolveDeptId(user);
        model.addAttribute("criteria", evaluationReportService.getDepartmentCriteria(deptId));
        model.addAttribute("gradeScales", evaluationReportService.getDepartmentGradeScales(deptId));
        model.addAttribute("evaluations", evaluationReportService.getDepartmentEvaluations(deptId));
        model.addAttribute("projects", projectRepository.findByDepartmentIdOrderByCreatedAtDesc(deptId)
                .stream().map(dtoMapper::toProjectDto).toList());
        model.addAttribute("pageTitle", "Evaluations, Rubrics & Grade Publication");
        model.addAttribute("pageSubtitle", "Manage 100%-weighted department rubrics, review scores, and release official student grades");
        return "department/evaluations";
    }

    @PostMapping("/evaluations/criteria")
    public String updateCriteria(@RequestParam Map<String, String> params,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes ra) {
        Map<Long, Double> weights = new HashMap<>();
        params.forEach((k, v) -> {
            if (k.startsWith("weight_")) {
                Long cid = Long.parseLong(k.substring("weight_".length()));
                weights.put(cid, Double.parseDouble(v));
            }
        });
        evaluationReportService.updateCriteriaWeights(resolveDeptId(user), weights, user.getUserId(), user.getUsername());
        ra.addFlashAttribute("successMessage", "Evaluation criteria weights updated (total 100%).");
        return "redirect:/department/evaluations";
    }

    @PostMapping("/evaluations/publish/{projectId}")
    public String publishGrades(@PathVariable Long projectId,
                                @AuthenticationPrincipal CustomUserDetails user,
                                RedirectAttributes ra) {
        evaluationReportService.publishProjectEvaluations(projectId, user.getUserId(), user.getUsername(), resolveDeptId(user));
        ra.addFlashAttribute("successMessage", "Project evaluations published to students.");
        return "redirect:/department/evaluations";
    }

    @GetMapping("/reports")
    public String reports(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long deptId = resolveDeptId(user);
        model.addAttribute("projects", projectRepository.findByDepartmentIdOrderByCreatedAtDesc(deptId)
                .stream().map(dtoMapper::toProjectDto).toList());
        model.addAttribute("documentsCount", projectRepository.findByDepartmentIdOrderByCreatedAtDesc(deptId).stream()
                .mapToInt(p -> documentStorageService.getProjectDocuments(p.getId()).size()).sum());
        model.addAttribute("pageTitle", "Departmental Reports & Exports");
        model.addAttribute("pageSubtitle", "Export verified project, supervision, and evaluation registers in CSV and PDF");
        return "department/reports";
    }

    @GetMapping("/reports/export.csv")
    public ResponseEntity<byte[]> exportCsv(@AuthenticationPrincipal CustomUserDetails user) {
        byte[] csv = evaluationReportService.exportDepartmentProjectsCsv(resolveDeptId(user));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dbu-department-projects.csv\"")
                .body(csv);
    }

    @GetMapping("/reports/export.pdf")
    public ResponseEntity<byte[]> exportPdf(@AuthenticationPrincipal CustomUserDetails user) {
        byte[] pdf = evaluationReportService.exportDepartmentProjectsPdf(resolveDeptId(user), user.getDepartmentName());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dbu-department-projects.pdf\"")
                .body(pdf);
    }
}
