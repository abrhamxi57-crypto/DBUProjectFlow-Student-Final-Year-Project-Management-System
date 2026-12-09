package com.university.supervision.dto;

import java.time.LocalDateTime;

public class AdvisorWorkloadDto {
    private final Long advisorId;
    private final Long userId;
    private final String employeeId;
    private final String fullName;
    private final String email;
    private final String departmentCode;
    private final String departmentName;
    private final String specialization;
    private final String academicRank;
    private final int teachingCreditHours;
    private final int maxTeamCapacity;
    private final long currentAssignedTeams;
    private final boolean available;

    public AdvisorWorkloadDto(Long advisorId, Long userId, String employeeId, String fullName, String email,
                              String departmentCode, String departmentName, String specialization,
                              String academicRank, int teachingCreditHours, int maxTeamCapacity,
                              long currentAssignedTeams, boolean available) {
        this.advisorId = advisorId;
        this.userId = userId;
        this.employeeId = employeeId;
        this.fullName = fullName;
        this.email = email;
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;
        this.specialization = specialization;
        this.academicRank = academicRank;
        this.teachingCreditHours = teachingCreditHours;
        this.maxTeamCapacity = maxTeamCapacity;
        this.currentAssignedTeams = currentAssignedTeams;
        this.available = available;
    }

    public Long getAdvisorId() { return advisorId; }
    public Long getUserId() { return userId; }
    public String getEmployeeId() { return employeeId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getDepartmentCode() { return departmentCode; }
    public String getDepartmentName() { return departmentName; }
    public String getSpecialization() { return specialization; }
    public String getAcademicRank() { return academicRank; }
    public int getTeachingCreditHours() { return teachingCreditHours; }
    public int getMaxTeamCapacity() { return maxTeamCapacity; }
    public long getCurrentAssignedTeams() { return currentAssignedTeams; }
    public boolean isAvailable() { return available; }
    public long getRemainingSlots() { return Math.max(0, maxTeamCapacity - currentAssignedTeams); }
    public int getUtilizationPercent() {
        return maxTeamCapacity <= 0 ? 100 : (int) Math.min(100, Math.round((currentAssignedTeams * 100.0) / maxTeamCapacity));
    }

    public record AssignmentHistoryDto(
            Long id,
            String projectCode,
            String projectTitle,
            String advisorName,
            String assignedByName,
            boolean active,
            String rationale,
            LocalDateTime assignedAt,
            LocalDateTime unassignedAt
    ) {}
}
