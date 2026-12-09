package com.university.supervision.repository;

import com.university.supervision.entity.AdvisorAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AdvisorAssignmentRepository extends JpaRepository<AdvisorAssignment, Long> {
    Optional<AdvisorAssignment> findByProjectIdAndActiveTrue(Long projectId);
    List<AdvisorAssignment> findByProjectIdOrderByAssignedAtDesc(Long projectId);
}
