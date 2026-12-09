package com.university.supervision.dto;

import com.university.supervision.enums.ProposalStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public class ProposalForm {
    private Long id;

    @NotBlank(message = "Project title is required")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Abstract is required")
    private String abstractText;

    @NotBlank(message = "Background is required")
    private String background;

    @NotBlank(message = "Problem statement is required")
    private String problemStatement;

    @NotBlank(message = "General objectives are required")
    private String generalObjectives;

    @NotBlank(message = "Specific objectives are required")
    private String specificObjectives;

    @NotBlank(message = "Scope is required")
    private String scope;

    @NotBlank(message = "Methodology is required")
    private String methodology;

    @NotBlank(message = "Expected outcomes are required")
    private String expectedOutcomes;

    @NotBlank(message = "References are required")
    private String referencesText;

    private String changeNote;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public String getChangeNote() { return changeNote; }
    public void setChangeNote(String changeNote) { this.changeNote = changeNote; }

    public record ProposalDto(
            Long id,
            Long projectId,
            String projectCode,
            Long teamId,
            String teamCode,
            String teamName,
            Integer versionNumber,
            String title,
            String abstractText,
            String background,
            String problemStatement,
            String generalObjectives,
            String specificObjectives,
            String scope,
            String methodology,
            String expectedOutcomes,
            String referencesText,
            ProposalStatus status,
            String submittedByName,
            LocalDateTime submittedAt,
            LocalDateTime reviewedAt,
            LocalDateTime updatedAt
    ) {}
}
