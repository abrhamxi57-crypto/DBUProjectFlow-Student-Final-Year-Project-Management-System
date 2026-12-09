package com.university.supervision.repository;

import com.university.supervision.entity.ProposalReview;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProposalReviewRepository extends JpaRepository<ProposalReview, Long> {
    @EntityGraph(attributePaths = {"reviewerUser"})
    List<ProposalReview> findByProposalIdOrderByReviewedAtDesc(Long proposalId);
}
