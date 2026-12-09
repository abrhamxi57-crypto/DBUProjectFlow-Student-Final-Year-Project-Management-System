package com.university.supervision.controller.student;

import com.university.supervision.dto.ProjectDto;
import com.university.supervision.dto.ProposalForm;
import com.university.supervision.dto.TeamDto;
import com.university.supervision.entity.Project;
import com.university.supervision.enums.DocumentCategory;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.ProjectRepository;
import com.university.supervision.security.CustomUserDetails;
import com.university.supervision.service.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

@Controller
@RequestMapping("/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentController {

    private final TeamService teamService;
    private final ProposalService proposalService;
    private final MeetingService meetingService;
    private final MilestoneService milestoneService;
    private final DocumentStorageService documentStorageService;
    private final PlagiarismService plagiarismService;
    private final ExaminerDefenseService examinerDefenseService;
    private final EvaluationReportService evaluationReportService;
    private final ProjectRepository projectRepository;
    private final DtoMapper dtoMapper;

    public StudentController(TeamService teamService,
                             ProposalService proposalService,
                             MeetingService meetingService,
                             MilestoneService milestoneService,
                             DocumentStorageService documentStorageService,
                             PlagiarismService plagiarismService,
                             ExaminerDefenseService examinerDefenseService,
                             EvaluationReportService evaluationReportService,
                             ProjectRepository projectRepository,
                             DtoMapper dtoMapper) {
        this.teamService = teamService;
        this.proposalService = proposalService;
        this.meetingService = meetingService;
        this.milestoneService = milestoneService;
        this.documentStorageService = documentStorageService;
        this.plagiarismService = plagiarismService;
        this.examinerDefenseService = examinerDefenseService;
        this.evaluationReportService = evaluationReportService;
        this.projectRepository = projectRepository;
        this.dtoMapper = dtoMapper;
    }

    private Optional<ProjectDto> resolveStudentProject(Long userId) {
        return teamService.getActiveTeamForStudent(userId)
                .flatMap(t -> projectRepository.findByTeamId(t.id()))
                .map(dtoMapper::toProjectDto);
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        var teamOpt = teamService.getActiveTeamForStudent(user.getUserId());
        var projectOpt = resolveStudentProject(user.getUserId());
        model.addAttribute("student", teamService.getStudentByUserId(user.getUserId()));
        model.addAttribute("team", teamOpt.orElse(null));
        model.addAttribute("project", projectOpt.orElse(null));
        model.addAttribute("pendingInvitations", teamService.getPendingInvitationsForStudent(user.getUserId()));
        if (projectOpt.isPresent()) {
            Long pid = projectOpt.get().id();
            model.addAttribute("proposals", proposalService.getProjectProposals(pid));
            model.addAttribute("milestones", milestoneService.getProjectMilestones(pid));
            model.addAttribute("meetings", meetingService.getProjectMeetings(pid));
            model.addAttribute("defenses", examinerDefenseService.getStudentDefenses(pid));
        }
        model.addAttribute("pageTitle", "Student Project Workspace");
        model.addAttribute("pageSubtitle", "Track team membership, proposal status, supervision meetings, and milestones");
        return "student/dashboard";
    }

    @GetMapping("/team")
    public String team(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        var student = teamService.getStudentByUserId(user.getUserId());
        var teamOpt = teamService.getActiveTeamForStudent(user.getUserId());
        model.addAttribute("student", student);
        model.addAttribute("team", teamOpt.orElse(null));
        model.addAttribute("pendingInvitations", teamService.getPendingInvitationsForStudent(user.getUserId()));
        if (teamOpt.isPresent()) {
            TeamDto t = teamOpt.get();
            model.addAttribute("teamInvitations", teamService.getTeamInvitations(t.id()));
            model.addAttribute("isLeader", t.leaderStudentId().equals(student.getId()));
            model.addAttribute("candidates", teamService.getEligibleInviteCandidates(user.getUserId()));
        }
        model.addAttribute("pageTitle", "Team Formation & Invitations");
        model.addAttribute("pageSubtitle", "Collaborate in a 3–4 member final-year project team within your department");
        return "student/team";
    }

    @PostMapping("/team/create")
    public String createTeam(@AuthenticationPrincipal CustomUserDetails user,
                             @RequestParam String teamName,
                             @RequestParam(required = false) String initialProjectTitle,
                             RedirectAttributes ra) {
        teamService.createTeam(user.getUserId(), teamName, initialProjectTitle);
        ra.addFlashAttribute("successMessage", "Project team created successfully.");
        return "redirect:/student/team";
    }

    @PostMapping("/team/invite")
    public String inviteMember(@AuthenticationPrincipal CustomUserDetails user,
                               @RequestParam Long teamId,
                               @RequestParam Long invitedStudentId,
                               @RequestParam(required = false) String message,
                               RedirectAttributes ra) {
        teamService.inviteStudent(user.getUserId(), teamId, invitedStudentId, message);
        ra.addFlashAttribute("successMessage", "Team invitation sent.");
        return "redirect:/student/team";
    }

    @PostMapping("/team/invitations/{id}/respond")
    public String respondInvitation(@PathVariable Long id,
                                    @RequestParam boolean accept,
                                    @AuthenticationPrincipal CustomUserDetails user,
                                    RedirectAttributes ra) {
        teamService.respondToInvitation(user.getUserId(), id, accept);
        ra.addFlashAttribute("successMessage", accept ? "Invitation accepted! You joined the team." : "Invitation declined.");
        return "redirect:/student/team";
    }

    @PostMapping("/team/leader")
    public String transferLeadership(@RequestParam Long teamId,
                                     @RequestParam Long newLeaderStudentId,
                                     @AuthenticationPrincipal CustomUserDetails user,
                                     RedirectAttributes ra) {
        teamService.changeTeamLeader(user.getUserId(), teamId, newLeaderStudentId);
        ra.addFlashAttribute("successMessage", "Team leadership transferred.");
        return "redirect:/student/team";
    }

    @PostMapping("/team/submit")
    public String submitTeam(@RequestParam Long teamId,
                             @AuthenticationPrincipal CustomUserDetails user,
                             RedirectAttributes ra) {
        teamService.submitTeamForApproval(user.getUserId(), teamId);
        ra.addFlashAttribute("successMessage", "Team submitted for departmental approval.");
        return "redirect:/student/team";
    }

    @GetMapping("/proposals")
    public String proposals(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        var projectOpt = resolveStudentProject(user.getUserId());
        model.addAttribute("project", projectOpt.orElse(null));
        if (projectOpt.isPresent()) {
            var proposals = proposalService.getProjectProposals(projectOpt.get().id());
            model.addAttribute("proposals", proposals);
            if (!proposals.isEmpty()) {
                model.addAttribute("latestReviews", proposalService.getProposalReviews(proposals.get(0).id()));
                model.addAttribute("versions", proposalService.getProposalVersions(proposals.get(0).id()));
            }
            if (!model.containsAttribute("proposalForm")) {
                ProposalForm form = new ProposalForm();
                if (!proposals.isEmpty() && (proposals.get(0).status().name().equals("DRAFT")
                        || proposals.get(0).status().name().equals("REVISION_REQUIRED"))) {
                    var latest = proposals.get(0);
                    form.setId(latest.id());
                    form.setTitle(latest.title());
                    form.setAbstractText(latest.abstractText());
                    form.setBackground(latest.background());
                    form.setProblemStatement(latest.problemStatement());
                    form.setGeneralObjectives(latest.generalObjectives());
                    form.setSpecificObjectives(latest.specificObjectives());
                    form.setScope(latest.scope());
                    form.setMethodology(latest.methodology());
                    form.setExpectedOutcomes(latest.expectedOutcomes());
                    form.setReferencesText(latest.referencesText());
                } else {
                    form.setTitle(projectOpt.get().title());
                }
                model.addAttribute("proposalForm", form);
            }
        }
        model.addAttribute("pageTitle", "Project Proposals");
        model.addAttribute("pageSubtitle", "Draft, submit, and revise structured final-year project proposals");
        return "student/proposals";
    }

    @PostMapping("/proposals/save")
    public String saveProposal(@AuthenticationPrincipal CustomUserDetails user,
                               @RequestParam Long projectId,
                               @RequestParam(defaultValue = "false") boolean submitNow,
                               @Valid @ModelAttribute("proposalForm") ProposalForm form,
                               BindingResult bindingResult,
                               RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            ra.addFlashAttribute("org.springframework.validation.BindingResult.proposalForm", bindingResult);
            ra.addFlashAttribute("proposalForm", form);
            ra.addFlashAttribute("errorMessage", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/student/proposals";
        }
        proposalService.saveOrUpdateProposal(user.getUserId(), projectId, form, submitNow);
        ra.addFlashAttribute("successMessage", submitNow ? "Proposal submitted for review." : "Proposal draft saved.");
        return "redirect:/student/proposals";
    }

    @GetMapping("/milestones")
    public String milestones(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        var projectOpt = resolveStudentProject(user.getUserId());
        model.addAttribute("project", projectOpt.orElse(null));
        if (projectOpt.isPresent()) {
            Long pid = projectOpt.get().id();
            model.addAttribute("milestones", milestoneService.getProjectMilestones(pid));
            model.addAttribute("documents", documentStorageService.getProjectDocuments(pid));
        }
        model.addAttribute("pageTitle", "Milestones & Progress");
        model.addAttribute("pageSubtitle", "Submit milestone deliverables and track automated progress percentage");
        return "student/milestones";
    }

    @PostMapping("/milestones/{id}/submit")
    public String submitMilestone(@PathVariable Long id,
                                  @RequestParam String submissionNote,
                                  @RequestParam(required = false) Long documentId,
                                  @AuthenticationPrincipal CustomUserDetails user,
                                  RedirectAttributes ra) {
        milestoneService.submitDeliverable(id, user.getUserId(), submissionNote, documentId);
        ra.addFlashAttribute("successMessage", "Milestone deliverable submitted for advisor review.");
        return "redirect:/student/milestones";
    }

    @GetMapping("/meetings")
    public String meetings(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        var projectOpt = resolveStudentProject(user.getUserId());
        model.addAttribute("project", projectOpt.orElse(null));
        if (projectOpt.isPresent()) {
            model.addAttribute("meetings", meetingService.getProjectMeetings(projectOpt.get().id()));
        }
        model.addAttribute("pageTitle", "Supervision Meetings");
        model.addAttribute("pageSubtitle", "Request weekly 30-minute weekday sessions and review advisor meeting notes");
        return "student/meetings";
    }

    @PostMapping("/meetings/request")
    public String requestMeeting(@RequestParam Long projectId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate meetingDate,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
                                 @RequestParam(required = false) String location,
                                 @RequestParam(required = false) String onlineMeetingUrl,
                                 @RequestParam String agenda,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes ra) {
        meetingService.scheduleMeeting(projectId, user.getUserId(), meetingDate, startTime, endTime,
                location, onlineMeetingUrl, agenda, false);
        ra.addFlashAttribute("successMessage", "Supervision meeting request submitted to your advisor.");
        return "redirect:/student/meetings";
    }

    @GetMapping("/documents")
    public String documents(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        var projectOpt = resolveStudentProject(user.getUserId());
        model.addAttribute("project", projectOpt.orElse(null));
        if (projectOpt.isPresent()) {
            Long pid = projectOpt.get().id();
            model.addAttribute("documents", documentStorageService.getProjectDocuments(pid));
            model.addAttribute("plagiarismChecks", plagiarismService.getProjectChecks(pid));
        }
        model.addAttribute("categories", DocumentCategory.values());
        model.addAttribute("pageTitle", "Project Documents & Plagiarism Checks");
        model.addAttribute("pageSubtitle", "Upload versioned deliverables securely and monitor institutional plagiarism reports");
        return "student/documents";
    }

    @PostMapping("/documents/upload")
    public String uploadDocument(@RequestParam Long projectId,
                                 @RequestParam(required = false) String title,
                                 @RequestParam(required = false) DocumentCategory category,
                                 @RequestParam(required = false) Long existingDocumentId,
                                 @RequestParam(required = false) String changeSummary,
                                 @RequestParam("file") MultipartFile file,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes ra) {
        documentStorageService.uploadDocument(projectId, user, title, category, existingDocumentId, changeSummary, file);
        ra.addFlashAttribute("successMessage", "Document uploaded and versioned securely.");
        return "redirect:/student/documents";
    }

    @GetMapping("/defense")
    public String defense(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        var projectOpt = resolveStudentProject(user.getUserId());
        model.addAttribute("project", projectOpt.orElse(null));
        if (projectOpt.isPresent()) {
            Long pid = projectOpt.get().id();
            // Confidential examiner identities are stripped by service layer unless department released
            model.addAttribute("defenses", examinerDefenseService.getStudentDefenses(pid));
            model.addAttribute("qualifications", examinerDefenseService.getQualificationHistory(pid));
            model.addAttribute("evaluations", evaluationReportService.getProjectEvaluationsForStudent(pid));
        }
        model.addAttribute("pageTitle", "Defense Qualification, Schedule & Results");
        model.addAttribute("pageSubtitle", "View qualification status, official defense timetable, and released final grades");
        return "student/defense";
    }
}
