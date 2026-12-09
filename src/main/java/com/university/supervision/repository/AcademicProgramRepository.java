package com.university.supervision.repository;

import com.university.supervision.entity.AcademicProgram;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AcademicProgramRepository extends JpaRepository<AcademicProgram, Long> {
    Optional<AcademicProgram> findByCode(String code);

    @EntityGraph(attributePaths = {"department"})
    List<AcademicProgram> findByDepartmentIdOrderByNameAsc(Long departmentId);

    @EntityGraph(attributePaths = {"department"})
    List<AcademicProgram> findAllByOrderByNameAsc();
}
