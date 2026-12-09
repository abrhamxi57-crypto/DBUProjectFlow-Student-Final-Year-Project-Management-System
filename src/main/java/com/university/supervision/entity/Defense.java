package com.university.supervision.entity;

import com.university.supervision.enums.DefenseMode;
import com.university.supervision.enums.DefenseStatus;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "defenses")
public class Defense {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "defense_room_id")
    private DefenseRoom defenseRoom;

    @Column(name = "defense_date", nullable = false)
    private LocalDate defenseDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "defense_mode", nullable = false, length = 30)
    private DefenseMode defenseMode;

    @Column(name = "online_meeting_url", length = 500)
    private String onlineMeetingUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private DefenseStatus status = DefenseStatus.SCHEDULED;

    @Column(columnDefinition = "TEXT")
    private String instructions;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheduled_by_user_id", nullable = false)
    private User scheduledByUser;

    @Column(name = "attendance_summary", columnDefinition = "TEXT")
    private String attendanceSummary;

    @Version
    private Long version = 0L;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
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
    public DefenseRoom getDefenseRoom() { return defenseRoom; }
    public void setDefenseRoom(DefenseRoom defenseRoom) { this.defenseRoom = defenseRoom; }
    public LocalDate getDefenseDate() { return defenseDate; }
    public void setDefenseDate(LocalDate defenseDate) { this.defenseDate = defenseDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public DefenseMode getDefenseMode() { return defenseMode; }
    public void setDefenseMode(DefenseMode defenseMode) { this.defenseMode = defenseMode; }
    public String getOnlineMeetingUrl() { return onlineMeetingUrl; }
    public void setOnlineMeetingUrl(String onlineMeetingUrl) { this.onlineMeetingUrl = onlineMeetingUrl; }
    public DefenseStatus getStatus() { return status; }
    public void setStatus(DefenseStatus status) { this.status = status; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public User getScheduledByUser() { return scheduledByUser; }
    public void setScheduledByUser(User scheduledByUser) { this.scheduledByUser = scheduledByUser; }
    public String getAttendanceSummary() { return attendanceSummary; }
    public void setAttendanceSummary(String attendanceSummary) { this.attendanceSummary = attendanceSummary; }
    public Long getVersion() { return version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
