package com.university.supervision.dto;

import com.university.supervision.enums.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class WorkflowDtos {

    public record InvitationDto(
            Long id,
            Long teamId,
            String teamCode,
            String teamName,
            String departmentName,
            String invitedStudentName,
            String invitedStudentIdNumber,
            String invitedByName,
            InvitationStatus status,
            String message,
            LocalDateTime createdAt,
            LocalDateTime respondedAt
    ) {}

    public record MeetingDto(
            Long id,
            Long projectId,
            String projectCode,
            String projectTitle,
            String teamName,
            String advisorName,
            String requestedByName,
            LocalDate meetingDate,
            LocalTime startTime,
            LocalTime endTime,
            Integer durationMinutes,
            String location,
            String onlineMeetingUrl,
            String agenda,
            MeetingStatus status,
            String meetingNotes,
            String followUpActions,
            LocalDate nextMeetingDate,
            List<AttendanceDto> attendanceList
    ) {}

    public record AttendanceDto(
            Long studentId,
            String studentName,
            String studentIdNumber,
            AttendanceStatus status,
            String remarks
    ) {}

    public record MilestoneDto(
            Long id,
            Long projectId,
            String projectCode,
            String projectTitle,
            String title,
            String description,
            Integer sequenceOrder,
            Double weightPercentage,
            LocalDate dueDate,
            MilestoneStatus status,
            boolean overdue,
            String advisorFeedback,
            LocalDateTime completedAt,
            List<SubmissionDto> submissions
    ) {}

    public record SubmissionDto(
            Long id,
            String submittedByName,
            String submissionNote,
            Long documentId,
            String documentTitle,
            SubmissionReviewStatus reviewStatus,
            String reviewerFeedback,
            String reviewedByName,
            LocalDateTime submittedAt,
            LocalDateTime reviewedAt
    ) {}

    public record DocumentDto(
            Long id,
            Long projectId,
            String projectCode,
            String title,
            DocumentCategory category,
            Integer currentVersion,
            String uploadedByName,
            LocalDateTime updatedAt,
            List<DocumentVersionDto> versions
    ) {}

    public record DocumentVersionDto(
            Long id,
            Integer versionNumber,
            String originalFilename,
            String contentType,
            Long fileSize,
            String formattedSize,
            String uploadedByName,
            String changeSummary,
            LocalDateTime uploadedAt
    ) {}

    public record PlagiarismDto(
            Long id,
            Long projectId,
            String projectCode,
            String projectTitle,
            String documentTitle,
            Integer documentVersionNumber,
            String provider,
            Double similarityPercentage,
            Double thresholdPercentage,
            PlagiarismStatus status,
            String reportReference,
            boolean hasReportFile,
            String reportOriginalFilename,
            String reviewerComments,
            String checkedByName,
            LocalDateTime checkedAt
    ) {}

    public record ExaminerAssignmentDto(
            Long id,
            Long projectId,
            String projectCode,
            String projectTitle,
            Long examinerId,
            String examinerName,
            String examinerEmployeeId,
            String examinerSpecialization,
            ExaminerRole examinerRole,
            boolean externalExaminer,
            LocalDateTime assignedAt
    ) {}

    /**
     * Student-safe defense view: NEVER includes confidential examiner names or assignments unless released.
     */
    public record DefenseDto(
            Long id,
            Long projectId,
            String projectCode,
            String projectTitle,
            String teamName,
            String advisorName,
            Long roomId,
            String roomDisplay,
            LocalDate defenseDate,
            LocalTime startTime,
            LocalTime endTime,
            DefenseMode defenseMode,
            String onlineMeetingUrl,
            DefenseStatus status,
            String instructions,
            String attendanceSummary,
            List<ExaminerAssignmentDto> examiners // Empty list for students when confidential
    ) {}

    public record EvaluationDto(
            Long id,
            Long projectId,
            String projectCode,
            String projectTitle,
            String evaluatorName,
            EvaluatorType evaluatorType,
            Double totalWeightedScore,
            String letterGrade,
            String comments,
            String recommendation,
            EvaluationStatus status,
            boolean published,
            LocalDateTime submittedAt,
            LocalDateTime publishedAt,
            List<ScoreDetailDto> scores
    ) {}

    public record ScoreDetailDto(
            Long criteriaId,
            String criteriaName,
            Double weightPercentage,
            Double score,
            Double maxScore,
            String remarks
    ) {}

    public record NotificationDto(
            Long id,
            String title,
            String message,
            NotificationCategory category,
            String linkUrl,
            boolean read,
            LocalDateTime createdAt
    ) {}
}
