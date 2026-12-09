package com.university.supervision.repository;

import com.university.supervision.entity.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    List<Evaluation> findByProjectIdOrderBySubmittedAtDesc(Long projectId);
    List<Evaluation> findByProjectIdAndPublishedTrueOrderBySubmittedAtDesc(Long projectId);
    Optional<Evaluation> findByProjectIdAndEvaluatorUserId(Long projectId, Long evaluatorUserId);
    List<Evaluation> findByEvaluatorUserIdOrderBySubmittedAtDesc(Long evaluatorUserId);
    List<Evaluation> findByProjectDepartmentIdOrderBySubmittedAtDesc(Long departmentId);
}
