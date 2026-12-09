package com.university.supervision.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "proposal_versions")
public class ProposalVersion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposal_id", nullable = false)
    private ProjectProposal proposal;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "abstract_text", nullable = false, columnDefinition = "TEXT")
    private String abstractText;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String background;

    @Column(name = "problem_statement", nullable = false, columnDefinition = "TEXT")
    private String problemStatement;

    @Column(name = "general_objectives", nullable = false, columnDefinition = "TEXT")
    private String generalObjectives;

    @Column(name = "specific_objectives", nullable = false, columnDefinition = "TEXT")
    private String specificObjectives;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String scope;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String methodology;

    @Column(name = "expected_outcomes", nullable = false, columnDefinition = "TEXT")
    private String expectedOutcomes;

    @Column(name = "references_text", nullable = false, columnDefinition = "TEXT")
    private String referencesText;

    @Column(name = "status_at_snapshot", nullable = false, length = 40)
    private String statusAtSnapshot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by_user_id", nullable = false)
    private User changedByUser;

    @Column(name = "change_note", length = 500)
    private String changeNote;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public ProjectProposal getProposal() { return proposal; }
    public void setProposal(ProjectProposal proposal) { this.proposal = proposal; }
    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAbstractText() { return abstractText; }
    public void setAbstractText(String abstractText) { this.abstractText = abstractText; }
    public String getBackground() { return background; }
    public void setBackground(String background) { this.background = background; }
    public String getProblemStatement() { return problemStatement; }
    public void setProblemStatement(String problemStatement) { this.problemStatement = problemStatement; }
    public String getGeneralObjectives() { return generalObjectives; }
    public void setGeneralObjectives(String generalObjectives) { this.generalObjectives = generalObjectives; }
    public String getSpecificObjectives() { return specificObjectives; }
    public void setSpecificObjectives(String specificObjectives) { this.specificObjectives = specificObjectives; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getMethodology() { return methodology; }
    public void setMethodology(String methodology) { this.methodology = methodology; }
    public String getExpectedOutcomes() { return expectedOutcomes; }
    public void setExpectedOutcomes(String expectedOutcomes) { this.expectedOutcomes = expectedOutcomes; }
    public String getReferencesText() { return referencesText; }
    public void setReferencesText(String referencesText) { this.referencesText = referencesText; }
    public String getStatusAtSnapshot() { return statusAtSnapshot; }
    public void setStatusAtSnapshot(String statusAtSnapshot) { this.statusAtSnapshot = statusAtSnapshot; }
    public User getChangedByUser() { return changedByUser; }
    public void setChangedByUser(User changedByUser) { this.changedByUser = changedByUser; }
    public String getChangeNote() { return changeNote; }
    public void setChangeNote(String changeNote) { this.changeNote = changeNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
