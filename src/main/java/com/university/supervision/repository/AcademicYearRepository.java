package com.university.supervision.repository;

import com.university.supervision.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    Optional<AcademicYear> findByYearCode(String yearCode);
    Optional<AcademicYear> findByCurrentYearTrue();
    List<AcademicYear> findAllByOrderByStartDateDesc();
}
