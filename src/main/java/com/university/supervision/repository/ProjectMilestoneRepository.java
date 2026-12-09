package com.university.supervision.repository;

import com.university.supervision.entity.ProjectMilestone;
import com.university.supervision.enums.MilestoneStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ProjectMilestoneRepository extends JpaRepository<ProjectMilestone, Long> {
    List<ProjectMilestone> findByProjectIdOrderBySequenceOrderAsc(Long projectId);
    List<ProjectMilestone> findByProjectAssignedAdvisorIdAndDueDateBeforeAndStatusNot(Long advisorId, LocalDate date, MilestoneStatus status);
    List<ProjectMilestone> findByProjectDepartmentIdAndDueDateBeforeAndStatusNot(Long departmentId, LocalDate date, MilestoneStatus status);
}
