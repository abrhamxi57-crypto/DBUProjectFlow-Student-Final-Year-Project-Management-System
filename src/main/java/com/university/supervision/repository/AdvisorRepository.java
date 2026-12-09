package com.university.supervision.repository;

import com.university.supervision.entity.Advisor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AdvisorRepository extends JpaRepository<Advisor, Long> {
    Optional<Advisor> findByUserId(Long userId);
    Optional<Advisor> findByEmployeeId(String employeeId);
    List<Advisor> findByDepartmentIdOrderByUserFullNameAsc(Long departmentId);
    List<Advisor> findByDepartmentIdAndAvailableTrueOrderByUserFullNameAsc(Long departmentId);
}
