package com.university.supervision.repository;

import com.university.supervision.entity.Project;
import com.university.supervision.enums.ProjectStatus;
import com.university.supervision.enums.QualificationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    @Override
    @EntityGraph(attributePaths = {"team", "department", "academicYear", "assignedAdvisor", "assignedAdvisor.user"})
    Optional<Project> findById(Long id);

    @EntityGraph(attributePaths = {"team", "department", "academicYear", "assignedAdvisor", "assignedAdvisor.user"})
    Optional<Project> findByTeamId(Long teamId);

    @EntityGraph(attributePaths = {"team", "department", "academicYear", "assignedAdvisor", "assignedAdvisor.user"})
    Optional<Project> findByProjectCode(String projectCode);

    @EntityGraph(attributePaths = {"team", "department", "academicYear", "assignedAdvisor", "assignedAdvisor.user"})
    List<Project> findByDepartmentIdOrderByCreatedAtDesc(Long departmentId);

    @EntityGraph(attributePaths = {"team", "department", "academicYear", "assignedAdvisor", "assignedAdvisor.user"})
    List<Project> findByAssignedAdvisorIdOrderByCreatedAtDesc(Long advisorId);

    long countByAssignedAdvisorId(Long advisorId);
    long countByDepartmentId(Long departmentId);
    long countByDepartmentIdAndStatus(Long departmentId, ProjectStatus status);
    long countByDepartmentIdAndQualificationStatus(Long departmentId, QualificationStatus qualificationStatus);

    @EntityGraph(attributePaths = {"team", "department", "academicYear", "assignedAdvisor", "assignedAdvisor.user"})
    @Query("SELECT p FROM Project p WHERE p.department.id = :deptId " +
           "AND (:status IS NULL OR p.status = :status) " +
           "AND (:q IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', CAST(:q AS string), '%')) OR LOWER(p.projectCode) LIKE LOWER(CONCAT('%', CAST(:q AS string), '%'))) " +
           "ORDER BY p.createdAt DESC")
    List<Project> searchDepartmentProjects(@Param("deptId") Long deptId, @Param("status") ProjectStatus status, @Param("q") String q);
}
