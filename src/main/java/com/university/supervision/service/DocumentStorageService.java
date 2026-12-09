package com.university.supervision.service;

import com.university.supervision.dto.WorkflowDtos.DocumentDto;
import com.university.supervision.entity.*;
import com.university.supervision.enums.DocumentCategory;
import com.university.supervision.enums.NotificationCategory;
import com.university.supervision.exception.BusinessException;
import com.university.supervision.exception.ResourceNotFoundException;
import com.university.supervision.exception.UnauthorizedAccessException;
import com.university.supervision.mapper.DtoMapper;
import com.university.supervision.repository.*;
import com.university.supervision.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class DocumentStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "txt", "md", "csv", "zip", "tar", "gz", "png", "jpg", "jpeg"
    );
    private static final Set<String> BLOCKED_EXTENSIONS = Set.of(
            "exe", "sh", "bat", "cmd", "msi", "js", "vbs", "ps1", "jsp", "php", "py", "jar", "war", "dll", "so", "html", "htm"
    );
    private static final long MAX_BYTES = 25L * 1024L * 1024L;

    private final Path storageRoot;
    private final ProjectDocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeamMembershipRepository membershipRepository;
    private final ExaminerAssignmentRepository examinerAssignmentRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final DtoMapper dtoMapper;

    public DocumentStorageService(@Value("${app.storage.dir:./storage/uploads}") String storageDir,
                                  ProjectDocumentRepository documentRepository,
                                  DocumentVersionRepository versionRepository,
                                  ProjectRepository projectRepository,
                                  UserRepository userRepository,
                                  StudentRepository studentRepository,
                                  TeamMembershipRepository membershipRepository,
                                  ExaminerAssignmentRepository examinerAssignmentRepository,
                                  NotificationService notificationService,
                                  AuditLogService auditLogService,
                                  DtoMapper dtoMapper) {
        this.storageRoot = Paths.get(storageDir).toAbsolutePath().normalize();
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.membershipRepository = membershipRepository;
        this.examinerAssignmentRepository = examinerAssignmentRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.dtoMapper = dtoMapper;
        try {
            Files.createDirectories(this.storageRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize managed storage directory: " + this.storageRoot, e);
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> getProjectDocuments(Long projectId) {
        return documentRepository.findByProjectIdOrderByUpdatedAtDesc(projectId)
                .stream()
                .map(d -> dtoMapper.toDocumentDto(d, versionRepository.findByDocumentIdOrderByVersionNumberDesc(d.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentVersion> getProjectDocumentVersions(Long projectId) {
        return versionRepository.findByDocumentProjectIdOrderByUploadedAtDesc(projectId);
    }

    @Transactional
    public DocumentDto uploadDocument(Long projectId, CustomUserDetails actor, String title,
                                      DocumentCategory category, Long existingDocumentId,
                                      String changeSummary, MultipartFile file) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found."));
        verifyProjectAccess(project, actor, true);
        User uploader = userRepository.findById(actor.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Uploader not found."));

        StoredFile stored = validateAndStoreFile(file);

        ProjectDocument document;
        int nextVersion;
        if (existingDocumentId != null) {
            document = documentRepository.findById(existingDocumentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Document record not found."));
            if (!document.getProject().getId().equals(project.getId())) {
                throw new UnauthorizedAccessException("Document does not belong to this project.");
            }
            nextVersion = document.getCurrentVersion() + 1;
            document.setCurrentVersion(nextVersion);
            document.setUploadedByUser(uploader);
        } else {
            if (title == null || title.isBlank()) {
                throw new BusinessException("Document title is required.");
            }
            document = new ProjectDocument();
            document.setProject(project);
            document.setTitle(title.trim());
            document.setCategory(category);
            document.setCurrentVersion(1);
            document.setUploadedByUser(uploader);
            nextVersion = 1;
        }
        document = documentRepository.save(document);

        DocumentVersion version = new DocumentVersion();
        version.setDocument(document);
        version.setVersionNumber(nextVersion);
        version.setOriginalFilename(stored.originalFilename());
        version.setStoredFilename(stored.storedFilename());
        version.setContentType(stored.contentType());
        version.setFileSize(stored.size());
        version.setChecksumSha256(stored.sha256());
        version.setUploadedByUser(uploader);
        version.setChangeSummary(changeSummary != null && !changeSummary.isBlank() ? changeSummary.trim() : "Uploaded v" + nextVersion);
        versionRepository.save(version);

        if (project.getAssignedAdvisor() != null && !project.getAssignedAdvisor().getUser().getId().equals(actor.getUserId())) {
            notificationService.notifyUser(project.getAssignedAdvisor().getUser(),
                    "New Document Uploaded: " + project.getProjectCode(),
                    uploader.getFullName() + " uploaded '" + document.getTitle() + "' (v" + nextVersion + ").",
                    NotificationCategory.DOCUMENT,
                    "/advisor/teams");
        }
        auditLogService.log(actor.getUserId(), actor.getUsername(), "DOCUMENT_UPLOADED",
                "ProjectDocument", String.valueOf(document.getId()),
                "Uploaded " + document.getTitle() + " v" + nextVersion + " (" + stored.originalFilename() + ")");

        return dtoMapper.toDocumentDto(document, versionRepository.findByDocumentIdOrderByVersionNumberDesc(document.getId()));
    }

    @Transactional(readOnly = true)
    public DownloadedFile loadDocumentVersion(Long versionId, CustomUserDetails actor) {
        DocumentVersion version = versionRepository.findById(versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Document version not found."));
        Project project = version.getDocument().getProject();
        verifyProjectAccess(project, actor, false);

        Path target = storageRoot.resolve(version.getStoredFilename()).normalize();
        if (!target.startsWith(storageRoot) || !Files.exists(target)) {
            throw new ResourceNotFoundException("Stored file could not be located on server storage.");
        }
        try {
            Resource resource = new UrlResource(target.toUri());
            return new DownloadedFile(resource, version.getOriginalFilename(), version.getContentType());
        } catch (IOException ex) {
            throw new BusinessException("Unable to read stored file.");
        }
    }

    public StoredFile storeReportFile(MultipartFile file) {
        return validateAndStoreFile(file);
    }

    public Resource loadStoredReportResource(String storedFilename) {
        Path target = storageRoot.resolve(storedFilename).normalize();
        if (!target.startsWith(storageRoot) || !Files.exists(target)) {
            throw new ResourceNotFoundException("Stored report file not found.");
        }
        try {
            return new UrlResource(target.toUri());
        } catch (IOException ex) {
            throw new BusinessException("Unable to read report file.");
        }
    }

    public void verifyProjectAccess(Project project, CustomUserDetails actor, boolean writeOperation) {
        if (actor.hasRole("ADMIN")) return;
        if (actor.hasRole("DEPARTMENT_HEAD") && actor.getDepartmentId() != null
                && actor.getDepartmentId().equals(project.getDepartment().getId())) {
            return;
        }
        if (actor.hasRole("ADVISOR") && project.getAssignedAdvisor() != null
                && project.getAssignedAdvisor().getUser().getId().equals(actor.getUserId())) {
            return;
        }
        if (!writeOperation && actor.hasRole("EXAMINER")
                && examinerAssignmentRepository.existsByProjectIdAndExaminerUserIdAndActiveTrue(project.getId(), actor.getUserId())) {
            return;
        }
        if (actor.hasRole("STUDENT")) {
            Student student = studentRepository.findByUserId(actor.getUserId()).orElse(null);
            if (student != null && membershipRepository.findByTeamIdAndStudentId(project.getTeam().getId(), student.getId())
                    .filter(TeamMembership::isActive).isPresent()) {
                return;
            }
        }
        throw new UnauthorizedAccessException("You are not authorized to access documents for project " + project.getProjectCode() + ".");
    }

    private StoredFile validateAndStoreFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please select a non-empty file to upload.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("File exceeds maximum allowed size of 25 MB.");
        }
        String originalName = Paths.get(file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.bin")
                .getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        int dotIdx = originalName.lastIndexOf('.');
        String ext = (dotIdx >= 0 && dotIdx < originalName.length() - 1)
                ? originalName.substring(dotIdx + 1).toLowerCase() : "";

        if (BLOCKED_EXTENSIONS.contains(ext) || !ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("File type '." + ext + "' is not permitted. Allowed types: PDF, Office docs, TXT, MD, CSV, ZIP/TAR.GZ, PNG/JPG.");
        }

        String storedName = UUID.randomUUID() + "." + ext;
        Path destination = storageRoot.resolve(storedName).normalize();
        if (!destination.startsWith(storageRoot)) {
            throw new BusinessException("Invalid storage path.");
        }

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            byte[] bytes = Files.readAllBytes(destination);
            String sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
            return new StoredFile(originalName, storedName, contentType, file.getSize(), sha256);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new BusinessException("Failed to securely store uploaded file: " + ex.getMessage());
        }
    }

    public record StoredFile(String originalFilename, String storedFilename, String contentType, long size, String sha256) {}
    public record DownloadedFile(Resource resource, String originalFilename, String contentType) {}
}
