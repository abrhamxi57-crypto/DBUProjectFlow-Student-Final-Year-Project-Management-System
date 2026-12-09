package com.university.supervision.repository;

import com.university.supervision.entity.EvaluationScore;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EvaluationScoreRepository extends JpaRepository<EvaluationScore, Long> {
    List<EvaluationScore> findByEvaluationIdOrderByCriteriaSequenceOrderAsc(Long evaluationId);
    void deleteByEvaluationId(Long evaluationId);
}
