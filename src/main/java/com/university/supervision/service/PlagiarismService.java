package com.university.supervision.service;

import com.university.supervision.dto.WorkflowDtos.PlagiarismDto;
import com.university.supervision.entity.*;
import com.university.supervision.enums.NotificationCategory;
import com.university.supervision.enums.PlagiarismStatus;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import com.university.supervision.service.DocumentStorageService.StoredFile;
import com.university.supervision.util.AcademicCalculationUtil;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class PlagiarismService {

    private final PlagiarismCheckRepository plagiarismRepository;
    private final ProjectRepository projectRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final TeamMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final SystemSettingService settingService;
    private final DocumentStorageService documentStorageService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public PlagiarismService(PlagiarismCheckRepository plagiarismRepository,
                             ProjectRepository projectRepository,
                             DocumentVersionRepository documentVersionRepository,
                             TeamMembershipRepository membershipRepository,
                             UserRepository userRepository,
                             SystemSettingService settingService,
                             DocumentStorageService documentStorageService,
                             NotificationService notificationService,
                             AuditLogService auditLogService,
                             DtoMapper dtoMapper) {
        this.plagiarismRepository = plagiarismRepository;
        this.projectRepository = projectRepository;
        this.documentVersionRepository = documentVersionRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.settingService = settingService;
        this.documentStorageService = documentStorageService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public List<PlagiarismDto> getProjectChecks(Long projectId) {
        return plagiarismRepository.findByProjectIdOrderByCheckedAtDesc(projectId)
                .stream().map(dtoMapper::toPlagiarismDto).toList();
    }

    @Transactional(readOnly = true)
    public List<PlagiarismDto> getDepartmentChecks(Long departmentId) {
        return plagiarismRepository.findByProjectDepartmentIdOrderByCheckedAtDesc(departmentId)
                .stream().map(dtoMapper::toPlagiarismDto).toList();
    }

    @Transactional(readOnly = true)
    public double getConfiguredThreshold() {
        return settingService.getDouble("plagiarism.max_similarity_percent", 25.0);
    }

    @Transactional(readOnly = true)
    public String getDefaultProvider() {
        return settingService.getString("plagiarism.default_provider", "Manual Institutional Check");
    }

    @Transactional
    public PlagiarismDto recordCheck(Long projectId, Long documentVersionId, Double similarityPercentage,
                                     String provider, String reportReference, String reviewerComments,
                                     PlagiarismStatus explicitStatus, MultipartFile reportFile,
                                     Long actorUserId, Long actorDeptId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        if (actorDeptId != null && !project.getDepartment().getId().equals(actorDeptId)) {
            throw new UnauthorizedAccessException("Cannot record plagiarism checks for another department.");
        }
        User checker = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (similarityPercentage == null || similarityPercentage < 0.0 || similarityPercentage > 100.0) {
            throw new BusinessException("Similarity percentage must be between 0% and 100%.");
        }

        double threshold = getConfiguredThreshold();
        PlagiarismStatus computedStatus = explicitStatus != null
                ? explicitStatus
                : AcademicCalculationUtil.determinePlagiarismStatus(similarityPercentage, threshold);

        DocumentVersion docVer = null;
        if (documentVersionId != null) {
            docVer = documentVersionRepository.findById(documentVersionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Document version not found."));
            if (!docVer.getDocument().getProject().getId().equals(project.getId())) {
                throw new BusinessException("Selected document version does not belong to this project.");
            }
        }

        PlagiarismCheck check = new PlagiarismCheck();
        check.setProject(project);
        check.setDocumentVersion(docVer);
        check.setProvider((provider != null && !provider.isBlank()) ? provider.trim() : getDefaultProvider());
        check.setSimilarityPercentage(AcademicCalculationUtil.round2(similarityPercentage));
        check.setThresholdPercentage(threshold);
        check.setStatus(computedStatus);
        check.setReportReference(reportReference);
        check.setReviewerComments(reviewerComments);
        check.setCheckedByUser(checker);

        if (reportFile != null && !reportFile.isEmpty()) {
            StoredFile stored = documentStorageService.storeReportFile(reportFile);
            check.setReportStoredFilename(stored.storedFilename());
            check.setReportOriginalFilename(stored.originalFilename());
        }

        check = plagiarismRepository.save(check);

        List<User> members = membershipRepository.findByTeamIdAndActiveTrueOrderByJoinedAtAsc(project.getTeam().getId())
                .stream().map(m -> m.getStudent().getUser()).toList();
        notificationService.notifyUsers(members,
                "Plagiarism Check Recorded: " + computedStatus.name(),
                String.format("Similarity: %.1f%% (Threshold: %.1f%%) via %s.", similarityPercentage, threshold, check.getProvider()),
                NotificationCategory.PLAGIARISM,
                "/student/documents");

        auditLogService.log(checker.getId(), checker.getEmail(), "PLAGIARISM_CHECK_RECORDED",
                "PlagiarismCheck", String.valueOf(check.getId()),
                String.format("Project %s similarity=%.1f%% status=%s", project.getProjectCode(), similarityPercentage, computedStatus));

        return dtoMapper.toPlagiarismDto(check);
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.DownloadedFile loadReportFile(Long checkId) {
        PlagiarismCheck check = plagiarismRepository.findById(checkId)
                .orElseThrow(() -> new ResourceNotFoundException("Plagiarism check record not found."));
        if (check.getReportStoredFilename() == null) {
            throw new ResourceNotFoundException("No report file attached to this plagiarism record.");
        }
        Resource res = documentStorageService.loadStoredReportResource(check.getReportStoredFilename());
        return new DocumentStorageService.DownloadedFile(res, check.getReportOriginalFilename(), "application/pdf");
    }
}
