package com.university.supervision.repository;

import com.university.supervision.entity.EvaluationCriteria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EvaluationCriteriaRepository extends JpaRepository<EvaluationCriteria, Long> {
    List<EvaluationCriteria> findByDepartmentIdAndActiveTrueOrderBySequenceOrderAsc(Long departmentId);
    List<EvaluationCriteria> findByDepartmentIdOrderBySequenceOrderAsc(Long departmentId);
}
