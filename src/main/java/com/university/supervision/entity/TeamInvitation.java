package com.university.supervision.entity;

import com.university.supervision.enums.InvitationStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "team_invitations")
public class TeamInvitation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private ProjectTeam team;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invited_student_id", nullable = false)
    private Student invitedStudent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invited_by_student_id", nullable = false)
    private Student invitedByStudent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(length = 500)
    private String message;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ProjectTeam getTeam() { return team; }
    public void setTeam(ProjectTeam team) { this.team = team; }
    public Student getInvitedStudent() { return invitedStudent; }
    public void setInvitedStudent(Student invitedStudent) { this.invitedStudent = invitedStudent; }
    public Student getInvitedByStudent() { return invitedByStudent; }
    public void setInvitedByStudent(Student invitedByStudent) { this.invitedByStudent = invitedByStudent; }
    public InvitationStatus getStatus() { return status; }
    public void setStatus(InvitationStatus status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getRespondedAt() { return respondedAt; }
    public void setRespondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
