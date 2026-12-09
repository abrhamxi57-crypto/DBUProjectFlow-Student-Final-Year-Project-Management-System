package com.university.supervision.util;

import com.university.supervision.entity.EvaluationCriteria;
import com.university.supervision.entity.GradeScale;
import com.university.supervision.entity.ProjectMilestone;
import com.university.supervision.enums.MilestoneStatus;
import com.university.supervision.enums.PlagiarismStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AcademicCalculationUtilTest {

    @Test
    void calculatesProjectProgressAcrossWeightedMilestones() {
        ProjectMilestone m1 = milestone(50.0, MilestoneStatus.COMPLETED);
        ProjectMilestone m2 = milestone(30.0, MilestoneStatus.SUBMITTED);
        ProjectMilestone m3 = milestone(20.0, MilestoneStatus.NOT_STARTED);

        double progress = AcademicCalculationUtil.calculateProjectProgress(List.of(m1, m2, m3));
        assertEquals(65.0, progress, 0.01);
    }

    @Test
    void validatesCriteriaWeightsSumTo100() {
        EvaluationCriteria c1 = criteria(1L, "Analysis", 40.0, 100.0);
        EvaluationCriteria c2 = criteria(2L, "Implementation", 60.0, 100.0);
        EvaluationCriteria c3 = criteria(3L, "Extra", 10.0, 100.0);

        assertTrue(AcademicCalculationUtil.weightsTotal100(List.of(c1, c2)));
        assertFalse(AcademicCalculationUtil.weightsTotal100(List.of(c1, c2, c3)));
    }

    @Test
    void calculatesWeightedScoreAndRejectsOutOfBoundsScore() {
        EvaluationCriteria c1 = criteria(1L, "Documentation", 40.0, 100.0);
        EvaluationCriteria c2 = criteria(2L, "Defense", 60.0, 100.0);

        double weighted = AcademicCalculationUtil.calculateWeightedScore(List.of(c1, c2), Map.of(1L, 80.0, 2L, 90.0));
        assertEquals(86.0, weighted, 0.01);

        assertThrows(IllegalArgumentException.class, () ->
                AcademicCalculationUtil.calculateWeightedScore(List.of(c1, c2), Map.of(1L, 105.0, 2L, 90.0)));
    }

    @Test
    void resolvesLetterGradeFromDepartmentScale() {
        GradeScale aPlus = grade("A+", 90.0, 100.0);
        GradeScale b = grade("B", 70.0, 74.99);
        assertEquals("A+", AcademicCalculationUtil.resolveLetterGrade(94.5, List.of(aPlus, b)));
        assertEquals("B", AcademicCalculationUtil.resolveLetterGrade(72.0, List.of(aPlus, b)));
    }

    @Test
    void evaluatesPlagiarismThresholdAndWeekdayDurationRules() {
        assertEquals(PlagiarismStatus.PASSED, AcademicCalculationUtil.determinePlagiarismStatus(18.5, 25.0));
        assertEquals(PlagiarismStatus.FLAGGED, AcademicCalculationUtil.determinePlagiarismStatus(28.0, 25.0));

        assertTrue(AcademicCalculationUtil.isWeekday(LocalDate.of(2026, 5, 11))); // Monday
        assertFalse(AcademicCalculationUtil.isWeekday(LocalDate.of(2026, 5, 10))); // Sunday
        assertEquals(30, AcademicCalculationUtil.calculateDurationMinutes(LocalTime.of(10, 0), LocalTime.of(10, 30)));
        assertThrows(IllegalArgumentException.class, () ->
                AcademicCalculationUtil.calculateDurationMinutes(LocalTime.of(10, 30), LocalTime.of(10, 0)));
    }

    private ProjectMilestone milestone(double weight, MilestoneStatus status) {
        ProjectMilestone m = new ProjectMilestone();
        m.setWeightPercentage(weight);
        m.setStatus(status);
        return m;
    }

    private EvaluationCriteria criteria(Long id, String name, double weight, double maxScore) {
        EvaluationCriteria c = new EvaluationCriteria() {
            @Override
            public Long getId() {
                return id;
            }
        };
        c.setName(name);
        c.setWeightPercentage(weight);
        c.setMaxScore(maxScore);
        c.setActive(true);
        return c;
    }

    private GradeScale grade(String letter, double min, double max) {
        GradeScale gs = new GradeScale();
        gs.setLetterGrade(letter);
        gs.setMinScore(min);
        gs.setMaxScore(max);
        return gs;
    }
}
