package com.university.supervision.repository;

import com.university.supervision.entity.Semester;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SemesterRepository extends JpaRepository<Semester, Long> {
    Optional<Semester> findByCurrentSemesterTrue();

    @EntityGraph(attributePaths = {"academicYear"})
    List<Semester> findByAcademicYearIdOrderBySemesterNumberAsc(Long academicYearId);

    @EntityGraph(attributePaths = {"academicYear"})
    List<Semester> findAllByOrderByStartDateDesc();
}
