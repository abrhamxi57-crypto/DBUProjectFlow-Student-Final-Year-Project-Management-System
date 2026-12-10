# Debre Berhan University — College of Computing

# Student Final-Year Project Supervision Management System

A full-stack, database-driven academic supervision platform designed to digitize and manage the complete Final-Year Project (FYP) lifecycle across the five departments of the College of Computing at Debre Berhan University.

## Departments

- Computer Science (CS)
- Information Technology (IT)
- Software Engineering (SE)
- Information Systems (IS)
- Data Science (DS)

---

## 1. Technology Stack

| Component | Technology |
|---|---|
| Backend | Java, Spring Boot 4.1.3 |
| Programming language | Java 21 compatibility (Java 27 installed locally) |
| Web framework | Spring MVC |
| ORM | Hibernate ORM |
| Persistence | Spring Data JPA |
| Security | Spring Security 7 |
| Validation | Spring Validation |
| Email | Spring Boot Mail, Gmail SMTP |
| Build tool | Maven |
| Database | MySQL 8.0.46 |
| Database migration | Flyway |
| Frontend | Thymeleaf, HTML5, CSS3, JavaScript |
| UI framework | Bootstrap 5.3.3 |
| Icons | Bootstrap Icons |
| Charts | Chart.js |
| Testing | JUnit 5, Mockito, Spring Boot Test, MockMvc |

---

## 2. Project Architecture

The application follows a layered modular architecture under:

`com.university.supervision`

Main packages:

- `config/` — Application configuration, security configuration, and demo data seeding.
- `security/` — Authentication services, custom user details, login rate limiting, and role-based authentication.
- `controller/` — Handles authentication, registration, departmental approval, and academic operations.
- `service/` — Business logic, registration processing, verification, and supervision workflows.
- `repository/` — Spring Data JPA database repositories.
- `entity/` — Database entities.
- `dto/` — Data transfer objects.
- `util/` — Academic calculations and reusable utilities.

---

## 3. Core Functional Modules

### 3.1 Authentication and Account Security

- User login and logout.
- BCrypt password hashing.
- Role-based access control.
- Separate dashboards for administrators, department heads, students, advisors, and examiners.
- Login rate limiting.
- CSRF protection.
- Email verification workflow.

### 3.2 Department and Academic Management

- Five computing departments.
- Department head accounts.
- User and role management.
- Academic year and semester management.
- Department-level academic governance.

### 3.3 Student Registration and Approval

- Student self-registration.
- Student information validation.
- Phone number registration.
- Department and program selection.
- Email verification using SMTP.
- Departmental registration review.
- Department head approval and rejection workflow.

Registration follows this process:

1. Student completes the registration form.
2. The system saves the registration information.
3. The system generates an email verification token.
4. The verification email is sent to the registered email address.
5. The student opens the verification link.
6. The system verifies the email address.
7. The department head reviews the registration.
8. The department head approves or rejects the registration.

### 3.4 Project Proposal Management

- Proposal creation and submission.
- Proposal review and revision.
- Advisor and departmental review.
- Proposal approval workflow.

### 3.5 Advisor Assignment

- Advisor assignment to student projects.
- Advisor workload monitoring.
- Assignment management.

### 3.6 Supervision Meetings

- Meeting requests.
- Advisor confirmation and rescheduling.
- Meeting records and follow-up actions.
- Student attendance tracking.

### 3.7 Milestone and Progress Tracking

- Project milestones.
- Deliverable submissions.
- Advisor verification.
- Progress monitoring.

### 3.8 Document Management

- Project document uploads.
- Version history.
- Secure document access.
- Role-based document downloads.

### 3.9 Plagiarism Verification

- Similarity checking workflow.
- Plagiarism status management.
- Similarity report attachments.

### 3.10 Examiner Management

- Internal and external examiner assignment.
- Examiner management.
- Conflict-of-interest checks.
- Confidential examiner information.

### 3.11 Defense Scheduling and Evaluation

- Defense scheduling.
- Room management.
- Examiner assignment.
- Rubric-based evaluation.
- Grade management and release.

### 3.12 Notifications and Reports

- In-app notifications.
- Email notifications.
- Departmental reports.
- Academic progress monitoring.
- CSV and PDF reporting.

---

## 4. Database Configuration

The locally tested application uses:

- Database system: MySQL 8.0.46
- Database name: `dbu_supervision`
- Database host: `127.0.0.1`
- Database port: `3306`
- Migration tool: Flyway

The application successfully connected to MySQL and validated three Flyway migrations.

Create the database using:

```sql
CREATE DATABASE dbu_supervision;
```

Database credentials should be supplied through environment variables, not committed to GitHub.

---

## 5. Running the Project Locally

### Requirements

Install:

- JDK 21 or compatible newer Java version.
- Maven.
- MySQL 8.0 or newer.
- Git.

### Step 1: Clone the project

```bash
git clone YOUR_GITHUB_REPOSITORY_URL
cd DBUProjectFlow-Student-Final-Year-Project-Management-System
```

### Step 2: Create the database

Open MySQL and execute:

```sql
CREATE DATABASE dbu_supervision;
```

### Step 3: Configure database credentials

In PowerShell:

```powershell
$env:DB_USERNAME = "root"
$securePassword = Read-Host "Enter MySQL password" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $securePassword).Password
```

### Step 4: Configure email sending (optional)

For Gmail SMTP:

```powershell
$env:MAIL_HOST = "smtp.gmail.com"
$env:MAIL_PORT = "587"
$env:MAIL_USERNAME = "YOUR_GMAIL@gmail.com"
$env:MAIL_FROM = "YOUR_GMAIL@gmail.com"

$secureMailPassword = Read-Host "Enter Gmail App Password" -AsSecureString
$env:MAIL_PASSWORD = [System.Net.NetworkCredential]::new("", $secureMailPassword).Password
```

Use a Gmail App Password rather than your normal Gmail password.

### Step 5: Build the project

```bash
mvn clean compile
```

### Step 6: Run tests

```bash
mvn test
```

### Step 7: Start the application

```bash
mvn spring-boot:run
```

The application runs at:

**http://localhost:3000**

Keep the PowerShell terminal running while using the application.

---

## 6. Email Verification

The application supports email verification through Gmail SMTP.

The sender configuration uses environment variables:

- `MAIL_HOST`
- `MAIL_PORT`
- `MAIL_USERNAME`
- `MAIL_PASSWORD`
- `MAIL_FROM`

Students must verify their registered email addresses before departmental approval can proceed.

If an email is not received, check the Gmail inbox, Spam folder, and backend logs.

---

## 7. Development Demo Accounts

When demo-data seeding is enabled and the database meets the seeder's requirements, the application can provision development accounts.

The demo credentials documented for development are:

**Password:** `Demo@2026!`

| Role | Email |
|---|---|
| System Administrator | `admin@dbu.edu.et` |
| CS Department Head | `head.cs@dbu.edu.et` |
| SE Department Head | `head.se@dbu.edu.et` |
| CS Academic Advisor | `dr.dawit@dbu.edu.et` |
| CS Academic Advisor | `ms.tigist@dbu.edu.et` |
| CS Student Leader | `abebe.t@dbu.edu.et` |
| CS Student Leader | `hasset.k@dbu.edu.et` |
| CS Student Candidate | `nathnael.d@dbu.edu.et` |
| CS Internal Examiner | `dr.selam@dbu.edu.et` |
| IT External Examiner | `prof.getachew@dbu.edu.et` |

**Security warning:** These are development-only demo credentials. Do not use them for production. Do not publish real user passwords or private credentials in a public repository.

---

## 8. GitHub Development Branch

The current development branch is:

`almost`

To upload changes:

```bash
git add .
git commit -m "Update DBU ProjectFlow system"
git push origin almost
```

Before pushing, verify that `.env` files, database passwords, Gmail App Passwords, private keys, and local backups are excluded from Git.

---

## 9. Project Goal

The main goal of this project is to provide a centralized academic supervision platform for Debre Berhan University's College of Computing.

The system aims to:

- Digitize student FYP registration.
- Improve communication between students and advisors.
- Simplify departmental approval.
- Organize proposal submission and evaluation.
- Track project milestones and academic progress.
- Improve defense scheduling and examination management.
- Provide secure academic records and reports.

---

**Project:** Student Final-Year Project Supervision Management System

**Institution:** Debre Berhan University

**College:** College of Computing

**Database:** MySQL

**Backend:** Spring Boot

**Development Branch:** `almost`
