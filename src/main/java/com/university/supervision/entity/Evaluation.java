package com.university.supervision.entity;

import com.university.supervision.enums.EvaluationStatus;
import com.university.supervision.enums.EvaluatorType;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "evaluations", uniqueConstraints = @UniqueConstraint(columnNames = {"project_id", "evaluator_user_id"}))
public class Evaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluator_user_id", nullable = false)
    private User evaluatorUser;

    @Enumerated(EnumType.STRING)
    @Column(name = "evaluator_type", nullable = false, length = 40)
    private EvaluatorType evaluatorType;

    @Column(name = "total_weighted_score", nullable = false)
    private Double totalWeightedScore;

    @Column(name = "letter_grade", nullable = false, length = 10)
    private String letterGrade;

    @Column(columnDefinition = "TEXT")
    private String comments;

    @Column(length = 60)
    private String recommendation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private EvaluationStatus status = EvaluationStatus.SUBMITTED;

    @Column(nullable = false)
    private boolean published = false;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @Version
    private Long version = 0L;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        if (submittedAt == null) submittedAt = LocalDateTime.now();
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public User getEvaluatorUser() { return evaluatorUser; }
    public void setEvaluatorUser(User evaluatorUser) { this.evaluatorUser = evaluatorUser; }
    public EvaluatorType getEvaluatorType() { return evaluatorType; }
    public void setEvaluatorType(EvaluatorType evaluatorType) { this.evaluatorType = evaluatorType; }
    public Double getTotalWeightedScore() { return totalWeightedScore; }
    public void setTotalWeightedScore(Double totalWeightedScore) { this.totalWeightedScore = totalWeightedScore; }
    public String getLetterGrade() { return letterGrade; }
    public void setLetterGrade(String letterGrade) { this.letterGrade = letterGrade; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }
    public EvaluationStatus getStatus() { return status; }
    public void setStatus(EvaluationStatus status) { this.status = status; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public Long getVersion() { return version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
