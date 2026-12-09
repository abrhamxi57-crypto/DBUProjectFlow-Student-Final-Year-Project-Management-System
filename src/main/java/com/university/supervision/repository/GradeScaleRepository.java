package com.university.supervision.repository;

import com.university.supervision.entity.GradeScale;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GradeScaleRepository extends JpaRepository<GradeScale, Long> {
    List<GradeScale> findByDepartmentIdOrderByMinScoreDesc(Long departmentId);
}
