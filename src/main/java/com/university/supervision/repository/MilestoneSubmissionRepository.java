package com.university.supervision.repository;

import com.university.supervision.entity.MilestoneSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MilestoneSubmissionRepository extends JpaRepository<MilestoneSubmission, Long> {
    List<MilestoneSubmission> findByMilestoneIdOrderBySubmittedAtDesc(Long milestoneId);
    List<MilestoneSubmission> findByMilestoneProjectIdOrderBySubmittedAtDesc(Long projectId);
}
