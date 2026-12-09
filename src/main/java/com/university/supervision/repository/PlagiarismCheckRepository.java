package com.university.supervision.repository;

import com.university.supervision.entity.PlagiarismCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PlagiarismCheckRepository extends JpaRepository<PlagiarismCheck, Long> {
    List<PlagiarismCheck> findByProjectIdOrderByCheckedAtDesc(Long projectId);
    List<PlagiarismCheck> findByProjectDepartmentIdOrderByCheckedAtDesc(Long departmentId);
}
