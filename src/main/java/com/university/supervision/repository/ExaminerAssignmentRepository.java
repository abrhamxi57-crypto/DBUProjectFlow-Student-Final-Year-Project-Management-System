package com.university.supervision.repository;

import com.university.supervision.entity.ExaminerAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExaminerAssignmentRepository extends JpaRepository<ExaminerAssignment, Long> {
    List<ExaminerAssignment> findByProjectIdAndActiveTrueOrderByAssignedAtAsc(Long projectId);
    List<ExaminerAssignment> findByExaminerIdAndActiveTrueOrderByAssignedAtDesc(Long examinerId);
    Optional<ExaminerAssignment> findByProjectIdAndExaminerIdAndActiveTrue(Long projectId, Long examinerId);
    long countByExaminerIdAndActiveTrue(Long examinerId);
    boolean existsByProjectIdAndExaminerUserIdAndActiveTrue(Long projectId, Long userId);
}
