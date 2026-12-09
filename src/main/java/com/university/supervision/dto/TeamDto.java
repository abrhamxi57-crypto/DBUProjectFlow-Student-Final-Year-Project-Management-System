package com.university.supervision.dto;

import com.university.supervision.enums.TeamStatus;
import java.time.LocalDateTime;
import java.util.List;

public record TeamDto(
        Long id,
        String teamCode,
        String teamName,
        Long departmentId,
        String departmentCode,
        String departmentName,
        String academicYearCode,
        String semesterName,
        Long leaderStudentId,
        String leaderName,
        TeamStatus status,
        String departmentRemarks,
        int activeMemberCount,
        List<TeamMemberDto> members,
        LocalDateTime createdAt
) {
    public record TeamMemberDto(
            Long studentId,
            Long userId,
            String studentIdNumber,
            String fullName,
            String email,
            String programName,
            Double cgpa,
            boolean leader
    ) {}
}
