package com.university.supervision.util;

import com.university.supervision.entity.EvaluationCriteria;
import com.university.supervision.entity.GradeScale;
import com.university.supervision.entity.ProjectMilestone;
import com.university.supervision.enums.MilestoneStatus;
import com.university.supervision.enums.PlagiarismStatus;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * Pure domain calculation and institutional rule validation utilities.
 */
public final class AcademicCalculationUtil {

    private AcademicCalculationUtil() {}

    /**
     * Calculates project progress percentage from milestone weights and statuses.
     * Completed milestones contribute 100% of their weight; submitted/in-review contribute 50%;
     * in-progress contribute 25%. Bounded [0.0, 100.0].
     */
    public static double calculateProjectProgress(List<ProjectMilestone> milestones) {
        if (milestones == null || milestones.isEmpty()) {
            return 0.0;
        }
        double totalWeight = milestones.stream()
                .mapToDouble(m -> m.getWeightPercentage() != null ? m.getWeightPercentage() : 0.0)
                .sum();
        if (totalWeight <= 0.0) {
            long completedCount = milestones.stream().filter(m -> m.getStatus() == MilestoneStatus.COMPLETED).count();
            return round2((completedCount * 100.0) / milestones.size());
        }
        double earned = 0.0;
        for (ProjectMilestone m : milestones) {
            double w = m.getWeightPercentage() != null ? m.getWeightPercentage() : 0.0;
            if (m.getStatus() == MilestoneStatus.COMPLETED) {
                earned += w;
            } else if (m.getStatus() == MilestoneStatus.SUBMITTED) {
                earned += w * 0.5;
            } else if (m.getStatus() == MilestoneStatus.IN_PROGRESS) {
                earned += w * 0.25;
            }
        }
        return round2(Math.min(100.0, Math.max(0.0, (earned / totalWeight) * 100.0)));
    }

    /**
     * Validates that active criteria weights total exactly 100% (within 0.01 floating tolerance).
     */
    public static boolean weightsTotal100(List<EvaluationCriteria> criteriaList) {
        if (criteriaList == null || criteriaList.isEmpty()) return false;
        double sum = criteriaList.stream()
                .filter(EvaluationCriteria::isActive)
                .mapToDouble(c -> c.getWeightPercentage() != null ? c.getWeightPercentage() : 0.0)
                .sum();
        return Math.abs(sum - 100.0) <= 0.01;
    }

    /**
     * Computes total weighted score out of 100 given criteria and submitted raw scores.
     */
    public static double calculateWeightedScore(List<EvaluationCriteria> criteriaList, Map<Long, Double> scoresByCriteriaId) {
        double total = 0.0;
        for (EvaluationCriteria c : criteriaList) {
            if (!c.isActive()) continue;
            Double raw = scoresByCriteriaId.get(c.getId());
            if (raw == null) {
                throw new IllegalArgumentException("Missing score for criterion: " + c.getName());
            }
            if (raw < 0.0 || raw > c.getMaxScore()) {
                throw new IllegalArgumentException("Score for " + c.getName() + " must be between 0 and " + c.getMaxScore());
            }
            double normalized = (c.getMaxScore() > 0.0) ? (raw / c.getMaxScore()) : 0.0;
            total += normalized * c.getWeightPercentage();
        }
        return round2(Math.min(100.0, Math.max(0.0, total)));
    }

    public static String resolveLetterGrade(double score, List<GradeScale> gradeScales) {
        if (gradeScales == null || gradeScales.isEmpty()) {
            return score >= 50.0 ? "PASS" : "FAIL";
        }
        for (GradeScale gs : gradeScales) {
            if (score >= gs.getMinScore() && score <= gs.getMaxScore()) {
                return gs.getLetterGrade();
            }
        }
        return gradeScales.stream()
                .filter(gs -> score >= gs.getMinScore())
                .findFirst()
                .map(GradeScale::getLetterGrade)
                .orElse("F");
    }

    public static PlagiarismStatus determinePlagiarismStatus(double similarityPercent, double thresholdPercent) {
        if (similarityPercent < 0.0 || similarityPercent > 100.0) {
            throw new IllegalArgumentException("Similarity percentage must be between 0 and 100.");
        }
        return similarityPercent > thresholdPercent ? PlagiarismStatus.FLAGGED : PlagiarismStatus.PASSED;
    }

    public static boolean isWeekday(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
    }

    public static int calculateDurationMinutes(LocalTime start, LocalTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        return (int) Duration.between(start, end).toMinutes();
    }

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
