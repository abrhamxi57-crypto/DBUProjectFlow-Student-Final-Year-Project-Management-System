package com.university.supervision.entity;

import com.university.supervision.enums.ExaminerRole;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "examiner_assignments")
public class ExaminerAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examiner_id", nullable = false)
    private Examiner examiner;

    @Enumerated(EnumType.STRING)
    @Column(name = "examiner_role", nullable = false, length = 40)
    private ExaminerRole examinerRole = ExaminerRole.INTERNAL;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by_user_id", nullable = false)
    private User assignedByUser;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt;

    @PrePersist
    void onCreate() {
        if (assignedAt == null) assignedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public Examiner getExaminer() { return examiner; }
    public void setExaminer(Examiner examiner) { this.examiner = examiner; }
    public ExaminerRole getExaminerRole() { return examinerRole; }
    public void setExaminerRole(ExaminerRole examinerRole) { this.examinerRole = examinerRole; }
    public User getAssignedByUser() { return assignedByUser; }
    public void setAssignedByUser(User assignedByUser) { this.assignedByUser = assignedByUser; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
}
