package com.university.supervision.controller.advisor;

import com.university.supervision.dto.ProjectDto;
import com.university.supervision.entity.Advisor;
import com.university.supervision.enums.*;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.repository.ProjectRepository;
import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.service.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/advisor")
@PreAuthorize("hasRole('ADVISOR')")
public class AdvisorController {

    private final AdvisorService advisorService;
    private final ProposalService proposalService;
    private final MeetingService meetingService;
    private final MilestoneService milestoneService;
    private final DocumentStorageService documentStorageService;
    private final ExaminerDefenseService examinerDefenseService;
    private final EvaluationReportService evaluationReportService;
    private final TeamService teamService;
    private final ProjectRepository projectRepository;

    public AdvisorController(AdvisorService advisorService,
                             ProposalService proposalService,
                             MeetingService meetingService,
                             MilestoneService milestoneService,
                             DocumentStorageService documentStorageService,
                             ExaminerDefenseService examinerDefenseService,
                             EvaluationReportService evaluationReportService,
                             TeamService teamService,
                             ProjectRepository projectRepository) {
        this.advisorService = advisorService;
        this.proposalService = proposalService;
        this.meetingService = meetingService;
        this.milestoneService = milestoneService;
        this.documentStorageService = documentStorageService;
        this.examinerDefenseService = examinerDefenseService;
        this.evaluationReportService = evaluationReportService;
        this.teamService = teamService;
        this.projectRepository = projectRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Advisor advisor = advisorService.getAdvisorByUserId(user.getUserId());
        List<ProjectDto> projects = advisorService.getAdvisorProjects(advisor.getId());
        var proposals = proposalService.getAdvisorProposals(advisor.getId());
        var meetings = meetingService.getAdvisorMeetings(advisor.getId());
        var overdueMilestones = milestoneService.getOverdueAdvisorMilestones(advisor.getId());

        int totalStudents = projects.stream()
                .mapToInt(p -> teamService.getTeamDto(p.teamId()).activeMemberCount())
                .sum();

        model.addAttribute("advisor", advisor);
        model.addAttribute("projects", projects);
        model.addAttribute("totalStudents", totalStudents);
        model.addAttribute("pendingProposalsCount", proposals.stream()
                .filter(p -> p.status() == ProposalStatus.SUBMITTED || p.status() == ProposalStatus.UNDER_REVIEW).count());
        model.addAttribute("upcomingMeetings", meetings.stream()
                .filter(m -> !m.meetingDate().isBefore(LocalDate.now()) && m.status() != MeetingStatus.CANCELLED).toList());
        model.addAttribute("overdueMilestones", overdueMilestones);
        model.addAttribute("pageTitle", "Academic Advisor Dashboard");
        model.addAttribute("pageSubtitle", advisor.getAcademicRank() + " · " + advisor.getSpecialization());
        return "advisor/dashboard";
    }

    @GetMapping("/teams")
    public String teams(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Advisor advisor = advisorService.getAdvisorByUserId(user.getUserId());
        List<ProjectDto> projects = advisorService.getAdvisorProjects(advisor.getId());
        Map<Long, com.university.supervision.dto.TeamDto> teamsByProject = new HashMap<>();
        Map<Long, List<com.university.supervision.dto.WorkflowDtos.DocumentDto>> docsByProject = new HashMap<>();
        for (ProjectDto p : projects) {
            teamsByProject.put(p.id(), teamService.getTeamDto(p.teamId()));
            docsByProject.put(p.id(), documentStorageService.getProjectDocuments(p.id()));
        }
        model.addAttribute("projects", projects);
        model.addAttribute("teamsByProject", teamsByProject);
        model.addAttribute("docsByProject", docsByProject);
        model.addAttribute("pageTitle", "Supervised Teams & Documents");
        model.addAttribute("pageSubtitle", "Review team rosters, student profiles, and submitted project documents");
        return "advisor/teams";
    }

    @GetMapping("/proposals")
    public String proposals(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Advisor advisor = advisorService.getAdvisorByUserId(user.getUserId());
        model.addAttribute("proposals", proposalService.getAdvisorProposals(advisor.getId()));
        model.addAttribute("decisions", ProposalDecision.values());
        model.addAttribute("pageTitle", "Proposal Reviews");
        model.addAttribute("pageSubtitle", "Evaluate team proposals, request revisions, or record approvals");
        return "advisor/proposals";
    }

    @PostMapping("/proposals/{id}/review")
    public String reviewProposal(@PathVariable Long id,
                                 @RequestParam ProposalDecision decision,
                                 @RequestParam String comments,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes ra) {
        var proposal = proposalService.getProposal(id);
        var project = projectRepository.findById(proposal.projectId()).orElseThrow();
        if (project.getAssignedAdvisor() == null || !project.getAssignedAdvisor().getUser().getId().equals(user.getUserId())) {
            throw new UnauthorizedAccessException("You can only review proposals for your assigned teams.");
        }
        proposalService.reviewProposal(id, decision, comments, user.getUserId());
        ra.addFlashAttribute("successMessage", "Proposal review decision saved.");
        return "redirect:/advisor/proposals";
    }

    @GetMapping("/meetings")
    public String meetings(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Advisor advisor = advisorService.getAdvisorByUserId(user.getUserId());
        List<ProjectDto> projects = advisorService.getAdvisorProjects(advisor.getId());
        Map<Long, com.university.supervision.dto.TeamDto> teamsByProject = new HashMap<>();
        for (ProjectDto p : projects) {
            teamsByProject.put(p.id(), teamService.getTeamDto(p.teamId()));
        }
        model.addAttribute("projects", projects);
        model.addAttribute("teamsByProject", teamsByProject);
        model.addAttribute("meetings", meetingService.getAdvisorMeetings(advisor.getId()));
        model.addAttribute("meetingStatuses", MeetingStatus.values());
        model.addAttribute("attendanceStatuses", AttendanceStatus.values());
        model.addAttribute("pageTitle", "Supervision Meetings & Attendance");
        model.addAttribute("pageSubtitle", "Schedule weekly sessions, confirm student requests, record attendance and follow-up notes");
        return "advisor/meetings";
    }

    @PostMapping("/meetings/schedule")
    public String scheduleMeeting(@RequestParam Long projectId,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate meetingDate,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
                                  @RequestParam(required = false) String location,
                                  @RequestParam(required = false) String onlineMeetingUrl,
                                  @RequestParam String agenda,
                                  @AuthenticationPrincipal CustomUserDetails user,
                                  RedirectAttributes ra) {
        meetingService.scheduleMeeting(projectId, user.getUserId(), meetingDate, startTime, endTime,
                location, onlineMeetingUrl, agenda, true);
        ra.addFlashAttribute("successMessage", "Supervision meeting confirmed.");
        return "redirect:/advisor/meetings";
    }

    @PostMapping("/meetings/{id}/update")
    public String updateMeeting(@PathVariable Long id,
                                @RequestParam MeetingStatus status,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate meetingDate,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
                                @RequestParam(required = false) String meetingNotes,
                                @RequestParam(required = false) String followUpActions,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate nextMeetingDate,
                                @RequestParam Map<String, String> allParams,
                                @AuthenticationPrincipal CustomUserDetails user,
                                RedirectAttributes ra) {
        Map<Long, AttendanceStatus> attendanceMap = new HashMap<>();
        allParams.forEach((k, v) -> {
            if (k.startsWith("att_") && v != null && !v.isBlank()) {
                Long studentId = Long.parseLong(k.substring("att_".length()));
                attendanceMap.put(studentId, AttendanceStatus.valueOf(v));
            }
        });
        meetingService.updateMeetingStatusAndNotes(id, user.getUserId(), status, meetingDate, startTime, endTime,
                meetingNotes, followUpActions, nextMeetingDate, attendanceMap);
        ra.addFlashAttribute("successMessage", "Meeting details and attendance saved.");
        return "redirect:/advisor/meetings";
    }

    @GetMapping("/milestones")
    public String milestones(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Advisor advisor = advisorService.getAdvisorByUserId(user.getUserId());
        List<ProjectDto> projects = advisorService.getAdvisorProjects(advisor.getId());
        Map<Long, List<com.university.supervision.dto.WorkflowDtos.MilestoneDto>> milestonesByProject = new HashMap<>();
        for (ProjectDto p : projects) {
            milestonesByProject.put(p.id(), milestoneService.getProjectMilestones(p.id()));
        }
        model.addAttribute("projects", projects);
        model.addAttribute("milestonesByProject", milestonesByProject);
        model.addAttribute("milestoneStatuses", MilestoneStatus.values());
        model.addAttribute("pageTitle", "Milestones & Progress Review");
        model.addAttribute("pageSubtitle", "Review deliverable submissions and verify milestone completion");
        return "advisor/milestones";
    }

    @PostMapping("/milestones/{id}/review")
    public String reviewMilestone(@PathVariable Long id,
                                  @RequestParam MilestoneStatus status,
                                  @RequestParam(required = false) String feedback,
                                  @AuthenticationPrincipal CustomUserDetails user,
                                  RedirectAttributes ra) {
        milestoneService.reviewMilestone(id, user.getUserId(), status, feedback);
        ra.addFlashAttribute("successMessage", "Milestone status and progress updated.");
        return "redirect:/advisor/milestones";
    }

    @PostMapping("/milestones/custom")
    public String addMilestone(@RequestParam Long projectId,
                               @RequestParam String title,
                               @RequestParam(required = false) String description,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
                               @RequestParam(defaultValue = "10") Double weightPercentage,
                               @AuthenticationPrincipal CustomUserDetails user,
                               RedirectAttributes ra) {
        milestoneService.createCustomMilestone(projectId, user.getUserId(), title, description, dueDate, weightPercentage);
        ra.addFlashAttribute("successMessage", "Custom milestone added.");
        return "redirect:/advisor/milestones";
    }

    @GetMapping("/qualifications")
    public String qualifications(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Advisor advisor = advisorService.getAdvisorByUserId(user.getUserId());
        List<ProjectDto> projects = advisorService.getAdvisorProjects(advisor.getId());
        Map<Long, List<com.university.supervision.entity.DefenseQualification>> historyByProject = new HashMap<>();
        for (ProjectDto p : projects) {
            historyByProject.put(p.id(), examinerDefenseService.getQualificationHistory(p.id()));
        }
        model.addAttribute("projects", projects);
        model.addAttribute("historyByProject", historyByProject);
        model.addAttribute("qualificationStatuses", QualificationStatus.values());
        model.addAttribute("pageTitle", "Defense Qualification Recommendations");
        model.addAttribute("pageSubtitle", "Assess readiness for final defense and submit formal recommendations");
        return "advisor/qualifications";
    }

    @PostMapping("/qualifications/{projectId}")
    public String qualifyProject(@PathVariable Long projectId,
                                 @RequestParam QualificationStatus status,
                                 @RequestParam String recommendation,
                                 @RequestParam(required = false) String comments,
                                 @RequestParam(required = false) String supportingEvidence,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes ra) {
        examinerDefenseService.recordQualification(projectId, user.getUserId(), status, recommendation, comments, supportingEvidence);
        ra.addFlashAttribute("successMessage", "Defense qualification recommendation recorded.");
        return "redirect:/advisor/qualifications";
    }

    @GetMapping("/evaluations")
    public String evaluations(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Advisor advisor = advisorService.getAdvisorByUserId(user.getUserId());
        List<ProjectDto> projects = advisorService.getAdvisorProjects(advisor.getId());
        Map<Long, List<com.university.supervision.entity.EvaluationCriteria>> criteriaByProject = new HashMap<>();
        for (ProjectDto p : projects) {
            criteriaByProject.put(p.id(), evaluationReportService.getDepartmentCriteria(p.departmentId()));
        }
        model.addAttribute("projects", projects);
        model.addAttribute("criteriaByProject", criteriaByProject);
        model.addAttribute("submittedEvaluations", evaluationReportService.getEvaluatorOwnEvaluations(user.getUserId()));
        model.addAttribute("pageTitle", "Advisor Evaluation");
        model.addAttribute("pageSubtitle", "Submit structured supervision evaluation scores for assigned projects");
        return "advisor/evaluations";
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
        evaluationReportService.submitEvaluation(projectId, user.getUserId(), EvaluatorType.ADVISOR,
                scores, remarks, comments, recommendation);
        ra.addFlashAttribute("successMessage", "Advisor evaluation submitted successfully.");
        return "redirect:/advisor/evaluations";
    }
}
