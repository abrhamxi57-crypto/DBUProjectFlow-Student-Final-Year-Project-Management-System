package com.university.supervision.entity;

import com.university.supervision.enums.PlagiarismStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "plagiarism_checks")
public class PlagiarismCheck {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_version_id")
    private DocumentVersion documentVersion;

    @Column(nullable = false, length = 120)
    private String provider = "Manual Institutional Check";

    @Column(name = "similarity_percentage", nullable = false)
    private Double similarityPercentage;

    @Column(name = "threshold_percentage", nullable = false)
    private Double thresholdPercentage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private PlagiarismStatus status;

    @Column(name = "report_reference", length = 255)
    private String reportReference;

    @Column(name = "report_stored_filename", length = 255)
    private String reportStoredFilename;

    @Column(name = "report_original_filename", length = 255)
    private String reportOriginalFilename;

    @Column(name = "reviewer_comments", columnDefinition = "TEXT")
    private String reviewerComments;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "checked_by_user_id", nullable = false)
    private User checkedByUser;

    @Column(name = "checked_at", nullable = false)
    private LocalDateTime checkedAt;

    @PrePersist
    void onCreate() {
        if (checkedAt == null) checkedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public DocumentVersion getDocumentVersion() { return documentVersion; }
    public void setDocumentVersion(DocumentVersion documentVersion) { this.documentVersion = documentVersion; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public Double getSimilarityPercentage() { return similarityPercentage; }
    public void setSimilarityPercentage(Double similarityPercentage) { this.similarityPercentage = similarityPercentage; }
    public Double getThresholdPercentage() { return thresholdPercentage; }
    public void setThresholdPercentage(Double thresholdPercentage) { this.thresholdPercentage = thresholdPercentage; }
    public PlagiarismStatus getStatus() { return status; }
    public void setStatus(PlagiarismStatus status) { this.status = status; }
    public String getReportReference() { return reportReference; }
    public void setReportReference(String reportReference) { this.reportReference = reportReference; }
    public String getReportStoredFilename() { return reportStoredFilename; }
    public void setReportStoredFilename(String reportStoredFilename) { this.reportStoredFilename = reportStoredFilename; }
    public String getReportOriginalFilename() { return reportOriginalFilename; }
    public void setReportOriginalFilename(String reportOriginalFilename) { this.reportOriginalFilename = reportOriginalFilename; }
    public String getReviewerComments() { return reviewerComments; }
    public void setReviewerComments(String reviewerComments) { this.reviewerComments = reviewerComments; }
    public User getCheckedByUser() { return checkedByUser; }
    public void setCheckedByUser(User checkedByUser) { this.checkedByUser = checkedByUser; }
    public LocalDateTime getCheckedAt() { return checkedAt; }
}
