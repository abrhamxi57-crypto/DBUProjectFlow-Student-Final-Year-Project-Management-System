package com.university.supervision.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.university.supervision.dto.WorkflowDtos.EvaluationDto;
import com.university.supervision.entity.*;
import com.university.supervision.enums.*;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import com.university.supervision.util.AcademicCalculationUtil;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class EvaluationReportService {

    private final EvaluationCriteriaRepository criteriaRepository;
    private final GradeScaleRepository gradeScaleRepository;
    private final EvaluationRepository evaluationRepository;
    private final EvaluationScoreRepository scoreRepository;
    private final ProjectRepository projectRepository;
    private final ExaminerAssignmentRepository examinerAssignmentRepository;
    private final TeamMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public EvaluationReportService(EvaluationCriteriaRepository criteriaRepository,
                                   GradeScaleRepository gradeScaleRepository,
                                   EvaluationRepository evaluationRepository,
                                   EvaluationScoreRepository scoreRepository,
                                   ProjectRepository projectRepository,
                                   ExaminerAssignmentRepository examinerAssignmentRepository,
                                   TeamMembershipRepository membershipRepository,
                                   UserRepository userRepository,
                                   NotificationService notificationService,
                                   AuditLogService auditLogService,
                                   DtoMapper dtoMapper) {
        this.criteriaRepository = criteriaRepository;
        this.gradeScaleRepository = gradeScaleRepository;
        this.evaluationRepository = evaluationRepository;
        this.scoreRepository = scoreRepository;
        this.projectRepository = projectRepository;
        this.examinerAssignmentRepository = examinerAssignmentRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public List<EvaluationCriteria> getDepartmentCriteria(Long departmentId) {
        return criteriaRepository.findByDepartmentIdAndActiveTrueOrderBySequenceOrderAsc(departmentId);
    }

    @Transactional(readOnly = true)
    public List<GradeScale> getDepartmentGradeScales(Long departmentId) {
        return gradeScaleRepository.findByDepartmentIdOrderByMinScoreDesc(departmentId);
    }

    @Transactional
    public void updateCriteriaWeights(Long departmentId, Map<Long, Double> weightsByCriteriaId, Long actorUserId, String actorEmail) {
        List<EvaluationCriteria> criteria = criteriaRepository.findByDepartmentIdAndActiveTrueOrderBySequenceOrderAsc(departmentId);
        double total = 0.0;
        for (EvaluationCriteria c : criteria) {
            Double newWeight = weightsByCriteriaId.get(c.getId());
            if (newWeight == null || newWeight < 0.0) {
                throw new BusinessException("Weight for " + c.getName() + " must be non-negative.");
            }
            c.setWeightPercentage(newWeight);
            total += newWeight;
        }
        if (Math.abs(total - 100.0) > 0.01) {
            throw new BusinessException("Evaluation criteria weights must total exactly 100% (currently " + AcademicCalculationUtil.round2(total) + "%).");
        }
        criteriaRepository.saveAll(criteria);
        auditLogService.log(actorUserId, actorEmail, "EVALUATION_CRITERIA_UPDATED",
                "Department", String.valueOf(departmentId), "Updated department evaluation rubric weights");
    }

    @Transactional(readOnly = true)
    public List<EvaluationDto> getProjectEvaluationsForStaff(Long projectId) {
        return evaluationRepository.findByProjectIdOrderBySubmittedAtDesc(projectId)
                .stream()
                .map(e -> dtoMapper.toEvaluationDto(e, scoreRepository.findByEvaluationIdOrderByCriteriaSequenceOrderAsc(e.getId()), false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluationDto> getDepartmentEvaluations(Long departmentId) {
        return evaluationRepository.findByProjectDepartmentIdOrderBySubmittedAtDesc(departmentId)
                .stream()
                .map(e -> dtoMapper.toEvaluationDto(e, scoreRepository.findByEvaluationIdOrderByCriteriaSequenceOrderAsc(e.getId()), false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluationDto> getEvaluatorOwnEvaluations(Long evaluatorUserId) {
        return evaluationRepository.findByEvaluatorUserIdOrderBySubmittedAtDesc(evaluatorUserId)
                .stream()
                .map(e -> dtoMapper.toEvaluationDto(e, scoreRepository.findByEvaluationIdOrderByCriteriaSequenceOrderAsc(e.getId()), false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluationDto> getProjectEvaluationsForStudent(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        boolean maskExaminer = !project.getDepartment().isExaminerIdentitiesReleased();
        return evaluationRepository.findByProjectIdAndPublishedTrueOrderBySubmittedAtDesc(projectId)
                .stream()
                .map(e -> dtoMapper.toEvaluationDto(
                        e,
                        scoreRepository.findByEvaluationIdOrderByCriteriaSequenceOrderAsc(e.getId()),
                        maskExaminer && e.getEvaluatorType() == EvaluatorType.EXAMINER))
                .toList();
    }

    @Transactional
    public EvaluationDto submitEvaluation(Long projectId, Long evaluatorUserId, EvaluatorType evaluatorType,
                                          Map<Long, Double> scoresByCriteriaId, Map<Long, String> remarksByCriteriaId,
                                          String comments, String recommendation) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        User evaluator = userRepository.findById(evaluatorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluator not found."));

        if (evaluatorType == EvaluatorType.EXAMINER) {
            if (!examinerAssignmentRepository.existsByProjectIdAndExaminerUserIdAndActiveTrue(projectId, evaluatorUserId)) {
                throw new UnauthorizedAccessException("You are not assigned as an examiner for project " + project.getProjectCode() + ".");
            }
        } else {
            if (project.getAssignedAdvisor() == null || !project.getAssignedAdvisor().getUser().getId().equals(evaluatorUserId)) {
                throw new UnauthorizedAccessException("You are not the assigned advisor for project " + project.getProjectCode() + ".");
            }
        }

        List<EvaluationCriteria> criteria = criteriaRepository.findByDepartmentIdAndActiveTrueOrderBySequenceOrderAsc(project.getDepartment().getId());
        if (!AcademicCalculationUtil.weightsTotal100(criteria)) {
            throw new BusinessException("Department evaluation criteria weights must total 100% before scoring.");
        }

        Evaluation existing = evaluationRepository.findByProjectIdAndEvaluatorUserId(projectId, evaluatorUserId).orElse(null);
        if (existing != null && (existing.getStatus() == EvaluationStatus.LOCKED || existing.isPublished())) {
            throw new BusinessException("Finalized or published evaluations cannot be overwritten.");
        }

        double totalWeightedScore;
        try {
            totalWeightedScore = AcademicCalculationUtil.calculateWeightedScore(criteria, scoresByCriteriaId);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ex.getMessage());
        }

        List<GradeScale> gradeScales = gradeScaleRepository.findByDepartmentIdOrderByMinScoreDesc(project.getDepartment().getId());
        String letterGrade = AcademicCalculationUtil.resolveLetterGrade(totalWeightedScore, gradeScales);

        Evaluation evaluation = existing != null ? existing : new Evaluation();
        evaluation.setProject(project);
        evaluation.setEvaluatorUser(evaluator);
        evaluation.setEvaluatorType(evaluatorType);
        evaluation.setTotalWeightedScore(totalWeightedScore);
        evaluation.setLetterGrade(letterGrade);
        evaluation.setComments(comments);
        evaluation.setRecommendation(recommendation);
        evaluation.setStatus(EvaluationStatus.SUBMITTED);
        evaluation = evaluationRepository.save(evaluation);

        scoreRepository.deleteByEvaluationId(evaluation.getId());
        for (EvaluationCriteria c : criteria) {
            EvaluationScore es = new EvaluationScore();
            es.setEvaluation(evaluation);
            es.setCriteria(c);
            es.setScore(scoresByCriteriaId.get(c.getId()));
            es.setMaxScore(c.getMaxScore());
            es.setRemarks(remarksByCriteriaId != null ? remarksByCriteriaId.get(c.getId()) : null);
            scoreRepository.save(es);
        }

        auditLogService.log(evaluatorUserId, evaluator.getEmail(), "EVALUATION_SUBMITTED",
                "Evaluation", String.valueOf(evaluation.getId()),
                String.format("Project %s score=%.2f (%s)", project.getProjectCode(), totalWeightedScore, letterGrade));

        return dtoMapper.toEvaluationDto(evaluation, scoreRepository.findByEvaluationIdOrderByCriteriaSequenceOrderAsc(evaluation.getId()), false);
    }

    @Transactional
    public void publishProjectEvaluations(Long projectId, Long deptHeadUserId, String deptHeadEmail, Long deptHeadDeptId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        if (deptHeadDeptId != null && !project.getDepartment().getId().equals(deptHeadDeptId)) {
            throw new UnauthorizedAccessException("Cannot publish evaluations outside your department.");
        }
        List<Evaluation> evaluations = evaluationRepository.findByProjectIdOrderBySubmittedAtDesc(projectId);
        if (evaluations.isEmpty()) {
            throw new BusinessException("No submitted evaluations exist for project " + project.getProjectCode() + ".");
        }
        LocalDateTime now = LocalDateTime.now();
        for (Evaluation e : evaluations) {
            e.setPublished(true);
            e.setStatus(EvaluationStatus.PUBLISHED);
            e.setPublishedAt(now);
            evaluationRepository.save(e);
        }
        project.setStatus(ProjectStatus.COMPLETED);
        projectRepository.save(project);

        List<User> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(project.getTeam().getId())
                .stream().map(m -> m.getStudent().getUser()).toList();
        notificationService.notifyUsers(members,
                "Final Project Evaluation Released",
                "Official evaluation scores and final grade for " + project.getProjectCode() + " are now published.",
                NotificationCategory.EVALUATION,
                "/student/defense");

        auditLogService.log(deptHeadUserId, deptHeadEmail, "EVALUATIONS_PUBLISHED",
                "Project", String.valueOf(project.getId()),
                "Published " + evaluations.size() + " evaluation records");
    }

    @Transactional(readOnly = true)
    public byte[] exportDepartmentProjectsCsv(Long departmentId) {
        List<Project> projects = projectRepository.findByDepartmentIdOrderByCreatedAtDesc(departmentId);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
             CSVPrinter csv = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("Project Code", "Project Title", "Team", "Status", "Progress (%)", "Advisor", "Qualification", "Published Avg Score")
                     .build())) {
            for (Project p : projects) {
                List<Evaluation> published = evaluationRepository.findByProjectIdAndPublishedTrueOrderBySubmittedAtDesc(p.getId());
                String avgScore = published.isEmpty() ? "N/A"
                        : String.format("%.2f", published.stream().mapToDouble(Evaluation::getTotalWeightedScore).average().orElse(0.0));
                csv.printRecord(
                        p.getProjectCode(),
                        p.getTitle(),
                        p.getTeam().getTeamName(),
                        p.getStatus().name(),
                        String.format("%.1f", p.getProgressPercentage()),
                        p.getAssignedAdvisor() != null ? p.getAssignedAdvisor().getUser().getFullName() : "Unassigned",
                        p.getQualificationStatus().name(),
                        avgScore
                );
            }
            csv.flush();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Failed to export CSV report: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportDepartmentProjectsPdf(Long departmentId, String departmentName) {
        List<Project> projects = projectRepository.findByDepartmentIdOrderByCreatedAtDesc(departmentId);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            Document doc = new Document(PageSize.A4.rotate(), 32, 32, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 33, 71));
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(71, 85, 105));
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(15, 23, 42));

            Paragraph title = new Paragraph("Debre Berhan University — College of Computing", titleFont);
            title.setSpacingAfter(4f);
            doc.add(title);
            Paragraph sub = new Paragraph("Final-Year Project Supervision Report · " + departmentName, subFont);
            sub.setSpacingAfter(14f);
            doc.add(sub);

            PdfPTable table = new PdfPTable(new float[]{1.4f, 2.8f, 1.5f, 1.4f, 0.9f, 1.8f, 1.2f});
            table.setWidthPercentage(100);

            String[] headers = {"Project Code", "Project Title", "Team", "Status", "Progress", "Advisor", "Qualification"};
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headFont));
                cell.setBackgroundColor(new Color(15, 33, 71));
                cell.setPadding(6f);
                table.addCell(cell);
            }

            for (Project p : projects) {
                addCell(table, p.getProjectCode(), cellFont);
                addCell(table, p.getTitle(), cellFont);
                addCell(table, p.getTeam().getTeamName(), cellFont);
                addCell(table, p.getStatus().name(), cellFont);
                addCell(table, String.format("%.0f%%", p.getProgressPercentage()), cellFont);
                addCell(table, p.getAssignedAdvisor() != null ? p.getAssignedAdvisor().getUser().getFullName() : "Unassigned", cellFont);
                addCell(table, p.getQualificationStatus().name(), cellFont);
            }

            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Failed to generate PDF report: " + ex.getMessage());
        }
    }

    private void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setPadding(5f);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        table.addCell(cell);
    }
}
