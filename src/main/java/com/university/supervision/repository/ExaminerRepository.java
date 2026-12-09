package com.university.supervision.repository;

import com.university.supervision.entity.Examiner;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExaminerRepository extends JpaRepository<Examiner, Long> {
    @EntityGraph(attributePaths = {"user", "department"})
    Optional<Examiner> findByUserId(Long userId);

    Optional<Examiner> findByEmployeeId(String employeeId);

    @EntityGraph(attributePaths = {"user", "department"})
    List<Examiner> findByDepartmentIdOrderByUserFullNameAsc(Long departmentId);

    @EntityGraph(attributePaths = {"user", "department"})
    List<Examiner> findByAvailableTrueOrderByUserFullNameAsc();
}
