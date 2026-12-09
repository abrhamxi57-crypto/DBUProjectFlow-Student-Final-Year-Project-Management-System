package com.university.supervision.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UserCreateForm {
    @NotBlank(message = "Full name is required")
    @Size(max = 150)
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid institutional email address")
    private String email;

    @NotBlank(message = "Initial password is required")
    @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
    private String password;

    @Size(max = 40)
    private String phone;

    @NotBlank(message = "Role is required")
    private String roleName;

    private Long departmentId;
    private String identifierCode; // Student ID or Employee ID
    private Long programId;
    private String specialization;
    private String academicRank = "Lecturer";
    private Integer teachingCreditHours = 12;
    private Integer maxCapacity = 4;
    private Double cgpa;
    private boolean externalExaminer = false;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getIdentifierCode() { return identifierCode; }
    public void setIdentifierCode(String identifierCode) { this.identifierCode = identifierCode; }
    public Long getProgramId() { return programId; }
    public void setProgramId(Long programId) { this.programId = programId; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public String getAcademicRank() { return academicRank; }
    public void setAcademicRank(String academicRank) { this.academicRank = academicRank; }
    public Integer getTeachingCreditHours() { return teachingCreditHours; }
    public void setTeachingCreditHours(Integer teachingCreditHours) { this.teachingCreditHours = teachingCreditHours; }
    public Integer getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(Integer maxCapacity) { this.maxCapacity = maxCapacity; }
    public Double getCgpa() { return cgpa; }
    public void setCgpa(Double cgpa) { this.cgpa = cgpa; }
    public boolean isExternalExaminer() { return externalExaminer; }
    public void setExternalExaminer(boolean externalExaminer) { this.externalExaminer = externalExaminer; }
}
