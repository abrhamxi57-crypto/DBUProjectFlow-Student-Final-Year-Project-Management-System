package com.university.supervision.repository;

import com.university.supervision.entity.ProjectProposal;
import com.university.supervision.enums.ProposalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProjectProposalRepository extends JpaRepository<ProjectProposal, Long> {
    List<ProjectProposal> findByProjectIdOrderByVersionNumberDesc(Long projectId);
    Optional<ProjectProposal> findTopByProjectIdOrderByVersionNumberDesc(Long projectId);
    List<ProjectProposal> findByProjectDepartmentIdOrderByUpdatedAtDesc(Long departmentId);
    List<ProjectProposal> findByProjectDepartmentIdAndStatusOrderByUpdatedAtDesc(Long departmentId, ProposalStatus status);
    List<ProjectProposal> findByProjectAssignedAdvisorIdOrderByUpdatedAtDesc(Long advisorId);
    long countByProjectDepartmentIdAndStatus(Long departmentId, ProposalStatus status);
}
