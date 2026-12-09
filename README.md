# Debre Berhan University — College of Computing
## Student Final-Year Project Supervision Management System

A full-stack, database-driven academic supervision platform digitizing the complete Final-Year Project (FYP) lifecycle across the 5 departments of the **College of Computing at Debre Berhan University**:
- **Computer Science (`CS`)**
- **Information Technology (`IT`)**
- **Software Engineering (`SE`)**
- **Information Systems (`IS`)**
- **Data Science (`DS`)**

---

## Technology Stack

- **Backend**: Java 21 LTS, Spring Boot 4.1.3, Spring MVC, Spring Data JPA, Hibernate ORM, Spring Security 7, Spring Validation, Spring Boot Mail, Maven
- **Database**: PostgreSQL 16 (Flyway database migrations `V1__init_schema.sql` & `V2__seed_reference_data.sql`, Hibernate `ddl-auto: validate`)
- **Frontend**: Thymeleaf Template Engine, HTML5, CSS3, Vanilla JavaScript, Bootstrap 5.3.3, Bootstrap Icons 1.11.3, Chart.js 4.4.4
- **Exports**: OpenPDF (`PDF` reports) and Apache Commons CSV (`CSV` registers)
- **Testing**: JUnit 5, Mockito, Spring Boot Test (`@SpringBootTest` + H2 PostgreSQL mode), MockMvc + Spring Security Test

---

## Architecture

Layered modular architecture under `com.university.supervision`:
- `config/` — Spring Security (`BCryptPasswordEncoder(10)`, RBAC, CSRF, session cookies), optional development data seeder (`APP_SEED_DEMO=true`)
- `security/` — `CustomUserDetailsService`, `LoginRateLimitFilter`, `RoleAuthenticationSuccessHandler`
- `controller/` — Dedicated role controllers (`admin`, `department`, `student`, `advisor`, `examiner`) plus `AuthController`, `DocumentController`, `NotificationController`
- `service/` — Transactional domain services enforcing institutional rules, workflow transitions, notifications, and audit logging
- `repository/` — Spring Data JPA repositories
- `entity/` & `enums/` — Normalized relational entities and workflow state enums matching Flyway migrations
- `dto/` & `mapper/` — DTO projections ensuring JPA entities and confidential examiner fields are never leaked to unauthorized views
- `util/` — `AcademicCalculationUtil` for milestone progress calculation, 100% rubric weight validation, weighted grading, plagiarism evaluation, and weekday/duration checks

---

## Core Functional Modules

1. **Authentication, RBAC & Account Security**: Form login, BCrypt hashing, role-based dashboards (`ADMIN`, `DEPARTMENT_HEAD`, `STUDENT`, `ADVISOR`, `EXAMINER`), login rate limiting, password reset tokens, and CSRF protection.
2. **Department & Academic Governance (Admin)**: Manage users, role assignments, account activation, 5 computing departments, BSc programs, academic years, semesters, policy settings, and immutable audit logs.
3. **Student Registration & Team Formation**: 3–4 member teams within the same department, invitations (accept/decline, no self-invite), single active team per academic year, leadership transfer, formation deadlines, and departmental approval with optional exception override.
4. **Structured Proposal Management**: Draft/submit/revise proposals with automatic version snapshots (`proposal_versions`), full advisor/department review logs, and title change locking after approval.
5. **Advisor Assignment & Workload Monitoring**: Track advisor capacity, teaching credit hours, and assignment rationale with overload prevention.
6. **Supervision Meetings & Attendance**: Monday–Friday supervision sessions (~30 min standard), student meeting requests, advisor confirmation/rescheduling, meeting notes, follow-up actions, and per-student attendance tracking.
7. **Milestone & Progress Tracking**: 10 seeded default milestones per approved proposal, custom advisor milestones, deliverable submission, advisor verification, overdue highlighting, and automatic progress percentage calculation.
8. **Secure Versioned Document Storage**: Files stored outside public web directories with UUID filenames, extension/MIME validation, version history, and role-checked authenticated downloads.
9. **Plagiarism Verification**: Manual Institutional Check workflow with configurable similarity thresholds (`plagiarism.similarity_threshold_percent`), status classification, and similarity report attachments.
10. **Confidential Examiner Management**: Assign internal/external examiners with conflict-of-interest checks (project advisor cannot examine own advisees) and strict student confidentiality until departmental release.
11. **Defense Qualification Gate**: Advisor formal qualification recommendations (`PENDING` / `QUALIFIED` / `NOT_QUALIFIED`) blocking defense scheduling until qualified.
12. **Defense Scheduling & Room Management**: `IN_PERSON`, `ONLINE`, and `HYBRID` modes with automated defense room and examiner schedule conflict detection.
13. **Weighted Rubric Evaluation & Grade Release**: 100%-weighted department rubrics, automatic letter grade mapping (`grade_scales`), and departmental publication lock preventing post-release tampering.
14. **Notifications & Reports**: In-app notification bell + unread counters + optional SMTP dispatch, Chart.js analytics, and CSV/PDF departmental project registers.

---

## Running Locally (Maven + PostgreSQL)

1. Copy environment variables:
   ```bash
   cp .env.example .env
   ```
2. Ensure PostgreSQL is running and database `dbu_supervision` exists.
3. Run tests:
   ```bash
   mvn -B test
   ```
4. Build and run on port `3000`:
   ```bash
   mvn -B package -DskipTests
   APP_SEED_DEMO=true java -jar target/supervision-1.0.0.jar
   ```
   Or use the helper script:
   ```bash
   bash scripts/start-dev.sh
   ```

---

## Running with Docker Compose

```bash
cp .env.example .env
# Optional: set APP_SEED_DEMO=true in .env for evaluation/demo accounts
docker compose up --build -d
```

Application is served at `http://localhost:3000` with PostgreSQL 16 persisted in `postgres_data` and uploaded deliverables in `uploaded_files`.

---

## Development Demo Accounts (`APP_SEED_DEMO=true`)

When `APP_SEED_DEMO=true` is enabled on an empty database, `DemoDataSeeder` provisions sample accounts for verification (password for all demo accounts: **`Demo@2026!`**):

| Role | Email | Notes |
| --- | --- | --- |
| System Administrator | `admin@dbu.edu.et` | College-wide governance & audit logs |
| Department Head (CS) | `head.cs@dbu.edu.et` | Computer Science Dept oversight |
| Department Head (SE) | `head.se@dbu.edu.et` | Software Engineering Dept oversight |
| Academic Advisor (CS) | `dr.dawit@dbu.edu.et` | Supervises `PRJ-CS-2026-001` |
| Academic Advisor (CS) | `ms.tigist@dbu.edu.et` | Supervises `PRJ-CS-2026-002` |
| Student Leader (CS Team 1) | `abebe.t@dbu.edu.et` | Team `Shewa AgriTech AI` (Defense Ready) |
| Student Leader (CS Team 2) | `hasset.k@dbu.edu.et` | Team `BlueNile Transit` (Proposal Stage) |
| Free Student Candidate (CS) | `nathnael.d@dbu.edu.et` | Eligible for team creation / invitations |
| Examiner (CS Internal) | `dr.selam@dbu.edu.et` | Chair Examiner on `PRJ-CS-2026-001` |
| Examiner (IT External) | `prof.getachew@dbu.edu.et` | External Examiner on `PRJ-CS-2026-001` |

> **Security Note**: `APP_SEED_DEMO` defaults to `false` in `application.yml`, `.env.example`, `Dockerfile`, and `docker-compose.yml` so production deployments never seed test users automatically.
