package com.university.supervision.entity;

import com.university.supervision.enums.ProposalDecision;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "proposal_reviews")
public class ProposalReview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposal_id", nullable = false)
    private ProjectProposal proposal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_user_id", nullable = false)
    private User reviewerUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ProposalDecision decision;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String comments;

    @Column(name = "reviewed_at", nullable = false)
    private LocalDateTime reviewedAt;

    @PrePersist
    void onCreate() {
        if (reviewedAt == null) reviewedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public ProjectProposal getProposal() { return proposal; }
    public void setProposal(ProjectProposal proposal) { this.proposal = proposal; }
    public User getReviewerUser() { return reviewerUser; }
    public void setReviewerUser(User reviewerUser) { this.reviewerUser = reviewerUser; }
    public ProposalDecision getDecision() { return decision; }
    public void setDecision(ProposalDecision decision) { this.decision = decision; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}
