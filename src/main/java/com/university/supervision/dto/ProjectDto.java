package com.university.supervision.dto;

import com.university.supervision.enums.ProjectStatus;
import com.university.supervision.enums.QualificationStatus;
import java.time.LocalDateTime;

public record ProjectDto(
        Long id,
        String projectCode,
        Long teamId,
        String teamCode,
        String teamName,
        Long departmentId,
        String departmentCode,
        String departmentName,
        String academicYearCode,
        String title,
        ProjectStatus status,
        Double progressPercentage,
        Long assignedAdvisorId,
        String advisorName,
        String advisorEmail,
        String advisorSpecialization,
        QualificationStatus qualificationStatus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
