package com.university.supervision.enums;

public enum RoleType {
    ADMIN("System Administrator"),
    DEPARTMENT_HEAD("Department Head"),
    STUDENT("Student"),
    ADVISOR("Academic Advisor"),
    EXAMINER("Examiner");

    private final String displayName;

    RoleType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
