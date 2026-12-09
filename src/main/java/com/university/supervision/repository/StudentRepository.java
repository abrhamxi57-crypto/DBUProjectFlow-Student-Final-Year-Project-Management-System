package com.university.supervision.repository;

import com.university.supervision.entity.Student;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    @EntityGraph(attributePaths = {"user", "department", "program", "academicYear"})
    Optional<Student> findByUserId(Long userId);

    Optional<Student> findByStudentIdNumber(String studentIdNumber);

    @EntityGraph(attributePaths = {"user", "department", "program", "academicYear"})
    List<Student> findByDepartmentIdAndAcademicYearIdOrderByUserFullNameAsc(Long departmentId, Long academicYearId);

    @EntityGraph(attributePaths = {"user", "department", "program", "academicYear"})
    List<Student> findByDepartmentIdOrderByUserFullNameAsc(Long departmentId);

    long countByDepartmentId(Long departmentId);
}
