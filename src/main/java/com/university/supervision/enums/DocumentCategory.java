package com.university.supervision.enums;

public enum DocumentCategory {
    PROPOSAL("Project Proposal"),
    PROPOSAL_REVISION("Proposal Revision"),
    REQUIREMENTS("Requirements Specification"),
    DESIGN("System Design Document"),
    SOURCE_CODE_ARCHIVE("Source Code Archive"),
    PROGRESS_REPORT("Progress Report"),
    FINAL_REPORT("Final Project Report"),
    PRESENTATION_SLIDES("Presentation Slides"),
    SUPPORTING_DOCUMENT("Supporting Document");

    private final String label;

    DocumentCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
