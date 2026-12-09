package com.university.supervision.repository;

import com.university.supervision.entity.ProposalVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProposalVersionRepository extends JpaRepository<ProposalVersion, Long> {
    List<ProposalVersion> findByProposalIdOrderByVersionNumberDesc(Long proposalId);
}
