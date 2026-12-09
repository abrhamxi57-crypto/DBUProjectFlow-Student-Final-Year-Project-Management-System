package com.university.supervision.repository;

import com.university.supervision.entity.DefenseQualification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DefenseQualificationRepository extends JpaRepository<DefenseQualification, Long> {
    List<DefenseQualification> findByProjectIdOrderByQualifiedAtDesc(Long projectId);
    Optional<DefenseQualification> findTopByProjectIdOrderByQualifiedAtDesc(Long projectId);
}
