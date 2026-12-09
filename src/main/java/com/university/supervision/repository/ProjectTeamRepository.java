package com.university.supervision.repository;

import com.university.supervision.entity.ProjectTeam;
import com.university.supervision.enums.TeamStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProjectTeamRepository extends JpaRepository<ProjectTeam, Long> {
    Optional<ProjectTeam> findByTeamCode(String teamCode);
    List<ProjectTeam> findByDepartmentIdOrderByCreatedAtDesc(Long departmentId);
    List<ProjectTeam> findByDepartmentIdAndStatusOrderByCreatedAtDesc(Long departmentId, TeamStatus status);
    long countByDepartmentId(Long departmentId);
    boolean existsByTeamCode(String teamCode);
}
