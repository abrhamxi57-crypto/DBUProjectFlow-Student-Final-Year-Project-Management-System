-- Debre Berhan University College of Computing
-- Student Final-Year Project Supervision Management System
-- V1: Core Normalized Schema

CREATE TABLE roles (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE permissions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role_id FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permissions_permission_id FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL UNIQUE,
    description TEXT,
    team_formation_deadline DATE,
    examiner_identities_released BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE academic_programs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    degree_level VARCHAR(40) NOT NULL DEFAULT 'BSc',
    duration_years INTEGER NOT NULL DEFAULT 4,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_academic_programs_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
);

CREATE TABLE academic_years (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    year_code VARCHAR(30) NOT NULL UNIQUE,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    current_year BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE semesters (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    academic_year_id BIGINT NOT NULL,
    name VARCHAR(60) NOT NULL,
    semester_number INTEGER NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    current_semester BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (academic_year_id, semester_number),
    CONSTRAINT fk_semesters_academic_year_id FOREIGN KEY (academic_year_id) REFERENCES academic_years(id) ON DELETE RESTRICT
);

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(40),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    department_id BIGINT,
    last_login_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
);

CREATE INDEX idx_users_department ON users(department_id);
CREATE INDEX idx_users_active ON users(active);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role_id FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE RESTRICT
);

CREATE TABLE password_reset_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token VARCHAR(120) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_password_reset_tokens_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE students (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    student_id_number VARCHAR(50) NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    program_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    cgpa DOUBLE PRECISION,
    eligible_for_fyp BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_students_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_students_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT,
    CONSTRAINT fk_students_program_id FOREIGN KEY (program_id) REFERENCES academic_programs(id) ON DELETE RESTRICT,
    CONSTRAINT fk_students_academic_year_id FOREIGN KEY (academic_year_id) REFERENCES academic_years(id) ON DELETE RESTRICT
);

CREATE INDEX idx_students_dept_year ON students(department_id, academic_year_id);

CREATE TABLE advisors (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    employee_id VARCHAR(50) NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    specialization VARCHAR(180) NOT NULL,
    academic_rank VARCHAR(80) NOT NULL DEFAULT 'Lecturer',
    teaching_credit_hours INTEGER NOT NULL DEFAULT 12,
    max_team_capacity INTEGER NOT NULL DEFAULT 4,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_advisors_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_advisors_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
);

CREATE INDEX idx_advisors_dept ON advisors(department_id);

CREATE TABLE examiners (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    employee_id VARCHAR(50) NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    specialization VARCHAR(180) NOT NULL,
    academic_rank VARCHAR(80) NOT NULL DEFAULT 'Assistant Professor',
    max_exam_capacity INTEGER NOT NULL DEFAULT 6,
    external_examiner BOOLEAN NOT NULL DEFAULT FALSE,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_examiners_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_examiners_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
);

CREATE INDEX idx_examiners_dept ON examiners(department_id);

CREATE TABLE project_teams (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    team_code VARCHAR(50) NOT NULL UNIQUE,
    team_name VARCHAR(140) NOT NULL,
    department_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    leader_student_id BIGINT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'FORMING',
    department_remarks TEXT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_project_teams_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_teams_academic_year_id FOREIGN KEY (academic_year_id) REFERENCES academic_years(id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_teams_semester_id FOREIGN KEY (semester_id) REFERENCES semesters(id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_teams_leader_student_id FOREIGN KEY (leader_student_id) REFERENCES students(id) ON DELETE RESTRICT
);

CREATE INDEX idx_teams_dept_year_status ON project_teams(department_id, academic_year_id, status);

CREATE TABLE team_memberships (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    team_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    left_at TIMESTAMP,
    UNIQUE (team_id, student_id),
    CONSTRAINT fk_team_memberships_team_id FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE RESTRICT,
    CONSTRAINT fk_team_memberships_student_id FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE RESTRICT
);

CREATE INDEX idx_memberships_student_active ON team_memberships(student_id, active);

CREATE TABLE team_invitations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    team_id BIGINT NOT NULL,
    invited_student_id BIGINT NOT NULL,
    invited_by_student_id BIGINT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'PENDING',
    message VARCHAR(500),
    responded_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_team_invitations_team_id FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE RESTRICT,
    CONSTRAINT fk_team_invitations_invited_student_id FOREIGN KEY (invited_student_id) REFERENCES students(id) ON DELETE RESTRICT,
    CONSTRAINT fk_team_invitations_invited_by_student_id FOREIGN KEY (invited_by_student_id) REFERENCES students(id) ON DELETE RESTRICT
);

CREATE INDEX idx_invitations_student_status ON team_invitations(invited_student_id, status);

CREATE TABLE projects (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_code VARCHAR(50) NOT NULL UNIQUE,
    team_id BIGINT NOT NULL UNIQUE,
    department_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'PROPOSAL_STAGE',
    progress_percentage DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    assigned_advisor_id BIGINT,
    qualification_status VARCHAR(40) NOT NULL DEFAULT 'PENDING',
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_projects_team_id FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE RESTRICT,
    CONSTRAINT fk_projects_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT,
    CONSTRAINT fk_projects_academic_year_id FOREIGN KEY (academic_year_id) REFERENCES academic_years(id) ON DELETE RESTRICT,
    CONSTRAINT fk_projects_assigned_advisor_id FOREIGN KEY (assigned_advisor_id) REFERENCES advisors(id) ON DELETE RESTRICT
);

CREATE INDEX idx_projects_dept_status ON projects(department_id, status);
CREATE INDEX idx_projects_advisor ON projects(assigned_advisor_id);

CREATE TABLE project_proposals (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    team_id BIGINT NOT NULL,
    version_number INTEGER NOT NULL DEFAULT 1,
    title VARCHAR(255) NOT NULL,
    abstract_text TEXT NOT NULL,
    background TEXT NOT NULL,
    problem_statement TEXT NOT NULL,
    general_objectives TEXT NOT NULL,
    specific_objectives TEXT NOT NULL,
    scope TEXT NOT NULL,
    methodology TEXT NOT NULL,
    expected_outcomes TEXT NOT NULL,
    references_text TEXT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
    submitted_by_user_id BIGINT,
    submitted_at TIMESTAMP,
    reviewed_at TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_project_proposals_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_proposals_team_id FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_proposals_submitted_by_user_id FOREIGN KEY (submitted_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_proposals_project_status ON project_proposals(project_id, status);

CREATE TABLE proposal_versions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    proposal_id BIGINT NOT NULL,
    version_number INTEGER NOT NULL,
    title VARCHAR(255) NOT NULL,
    abstract_text TEXT NOT NULL,
    background TEXT NOT NULL,
    problem_statement TEXT NOT NULL,
    general_objectives TEXT NOT NULL,
    specific_objectives TEXT NOT NULL,
    scope TEXT NOT NULL,
    methodology TEXT NOT NULL,
    expected_outcomes TEXT NOT NULL,
    references_text TEXT NOT NULL,
    status_at_snapshot VARCHAR(40) NOT NULL,
    changed_by_user_id BIGINT NOT NULL,
    change_note VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_proposal_versions_proposal_id FOREIGN KEY (proposal_id) REFERENCES project_proposals(id) ON DELETE RESTRICT,
    CONSTRAINT fk_proposal_versions_changed_by_user_id FOREIGN KEY (changed_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE proposal_reviews (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    proposal_id BIGINT NOT NULL,
    reviewer_user_id BIGINT NOT NULL,
    decision VARCHAR(40) NOT NULL,
    comments TEXT NOT NULL,
    reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_proposal_reviews_proposal_id FOREIGN KEY (proposal_id) REFERENCES project_proposals(id) ON DELETE RESTRICT,
    CONSTRAINT fk_proposal_reviews_reviewer_user_id FOREIGN KEY (reviewer_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE advisor_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    advisor_id BIGINT NOT NULL,
    assigned_by_user_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    rationale VARCHAR(500),
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    unassigned_at TIMESTAMP,
    CONSTRAINT fk_advisor_assignments_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_advisor_assignments_advisor_id FOREIGN KEY (advisor_id) REFERENCES advisors(id) ON DELETE RESTRICT,
    CONSTRAINT fk_advisor_assignments_assigned_by_user_id FOREIGN KEY (assigned_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_advisor_assignments_project ON advisor_assignments(project_id, active);

CREATE TABLE supervision_meetings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    advisor_id BIGINT NOT NULL,
    requested_by_user_id BIGINT NOT NULL,
    meeting_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    duration_minutes INTEGER NOT NULL DEFAULT 30,
    location VARCHAR(180),
    online_meeting_url VARCHAR(500),
    agenda TEXT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'REQUESTED',
    meeting_notes TEXT,
    follow_up_actions TEXT,
    next_meeting_date DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_supervision_meetings_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_supervision_meetings_advisor_id FOREIGN KEY (advisor_id) REFERENCES advisors(id) ON DELETE RESTRICT,
    CONSTRAINT fk_supervision_meetings_requested_by_user_id FOREIGN KEY (requested_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_meetings_project_date ON supervision_meetings(project_id, meeting_date);

CREATE TABLE meeting_attendance (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    meeting_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    attendance_status VARCHAR(30) NOT NULL DEFAULT 'PRESENT',
    remarks VARCHAR(255),
    UNIQUE (meeting_id, student_id),
    CONSTRAINT fk_meeting_attendance_meeting_id FOREIGN KEY (meeting_id) REFERENCES supervision_meetings(id) ON DELETE RESTRICT,
    CONSTRAINT fk_meeting_attendance_student_id FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE RESTRICT
);

CREATE TABLE project_milestones (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    sequence_order INTEGER NOT NULL,
    weight_percentage DOUBLE PRECISION NOT NULL DEFAULT 10.0,
    due_date DATE NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'NOT_STARTED',
    advisor_feedback TEXT,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_project_milestones_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT
);

CREATE INDEX idx_milestones_project_seq ON project_milestones(project_id, sequence_order);

CREATE TABLE project_documents (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(50) NOT NULL,
    current_version INTEGER NOT NULL DEFAULT 1,
    uploaded_by_user_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_project_documents_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_documents_uploaded_by_user_id FOREIGN KEY (uploaded_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_documents_project ON project_documents(project_id);

CREATE TABLE document_versions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT NOT NULL,
    version_number INTEGER NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL UNIQUE,
    content_type VARCHAR(150) NOT NULL,
    file_size BIGINT NOT NULL,
    checksum_sha256 VARCHAR(128) NOT NULL,
    uploaded_by_user_id BIGINT NOT NULL,
    change_summary VARCHAR(500),
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_document_versions_document_id FOREIGN KEY (document_id) REFERENCES project_documents(id) ON DELETE RESTRICT,
    CONSTRAINT fk_document_versions_uploaded_by_user_id FOREIGN KEY (uploaded_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE milestone_submissions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    milestone_id BIGINT NOT NULL,
    submitted_by_student_id BIGINT NOT NULL,
    submission_note TEXT NOT NULL,
    document_id BIGINT,
    review_status VARCHAR(40) NOT NULL DEFAULT 'PENDING_REVIEW',
    reviewer_feedback TEXT,
    reviewed_by_user_id BIGINT,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP,
    CONSTRAINT fk_milestone_submissions_milestone_id FOREIGN KEY (milestone_id) REFERENCES project_milestones(id) ON DELETE RESTRICT,
    CONSTRAINT fk_milestone_submissions_submitted_by_student_id FOREIGN KEY (submitted_by_student_id) REFERENCES students(id) ON DELETE RESTRICT,
    CONSTRAINT fk_milestone_submissions_document_id FOREIGN KEY (document_id) REFERENCES project_documents(id) ON DELETE RESTRICT,
    CONSTRAINT fk_milestone_submissions_reviewed_by_user_id FOREIGN KEY (reviewed_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE plagiarism_checks (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    document_version_id BIGINT,
    provider VARCHAR(120) NOT NULL DEFAULT 'Manual Institutional Check',
    similarity_percentage DOUBLE PRECISION NOT NULL,
    threshold_percentage DOUBLE PRECISION NOT NULL,
    status VARCHAR(40) NOT NULL,
    report_reference VARCHAR(255),
    report_stored_filename VARCHAR(255),
    report_original_filename VARCHAR(255),
    reviewer_comments TEXT,
    checked_by_user_id BIGINT NOT NULL,
    checked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_plagiarism_checks_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_plagiarism_checks_document_version_id FOREIGN KEY (document_version_id) REFERENCES document_versions(id) ON DELETE RESTRICT,
    CONSTRAINT fk_plagiarism_checks_checked_by_user_id FOREIGN KEY (checked_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_plagiarism_project ON plagiarism_checks(project_id);

CREATE TABLE examiner_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    examiner_id BIGINT NOT NULL,
    examiner_role VARCHAR(40) NOT NULL DEFAULT 'INTERNAL',
    assigned_by_user_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_examiner_assignments_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_examiner_assignments_examiner_id FOREIGN KEY (examiner_id) REFERENCES examiners(id) ON DELETE RESTRICT,
    CONSTRAINT fk_examiner_assignments_assigned_by_user_id FOREIGN KEY (assigned_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_examiner_assignments_project ON examiner_assignments(project_id, active);
CREATE INDEX idx_examiner_assignments_examiner ON examiner_assignments(examiner_id, active);

CREATE TABLE defense_qualifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    advisor_id BIGINT NOT NULL,
    status VARCHAR(40) NOT NULL,
    recommendation TEXT NOT NULL,
    comments TEXT,
    supporting_evidence TEXT,
    qualified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_defense_qualifications_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_defense_qualifications_advisor_id FOREIGN KEY (advisor_id) REFERENCES advisors(id) ON DELETE RESTRICT
);

CREATE TABLE defense_rooms (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT,
    building VARCHAR(120) NOT NULL,
    room_number VARCHAR(60) NOT NULL,
    capacity INTEGER NOT NULL DEFAULT 30,
    equipment VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (building, room_number),
    CONSTRAINT fk_defense_rooms_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
);

CREATE TABLE defenses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    defense_room_id BIGINT,
    defense_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    defense_mode VARCHAR(30) NOT NULL,
    online_meeting_url VARCHAR(500),
    status VARCHAR(40) NOT NULL DEFAULT 'SCHEDULED',
    instructions TEXT,
    scheduled_by_user_id BIGINT NOT NULL,
    attendance_summary TEXT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_defenses_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_defenses_defense_room_id FOREIGN KEY (defense_room_id) REFERENCES defense_rooms(id) ON DELETE RESTRICT,
    CONSTRAINT fk_defenses_scheduled_by_user_id FOREIGN KEY (scheduled_by_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_defenses_date_room ON defenses(defense_date, defense_room_id);

CREATE TABLE evaluation_criteria (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    weight_percentage DOUBLE PRECISION NOT NULL,
    max_score DOUBLE PRECISION NOT NULL DEFAULT 100.0,
    sequence_order INTEGER NOT NULL DEFAULT 1,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_evaluation_criteria_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
);

CREATE TABLE grade_scales (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    letter_grade VARCHAR(10) NOT NULL,
    min_score DOUBLE PRECISION NOT NULL,
    max_score DOUBLE PRECISION NOT NULL,
    grade_point DOUBLE PRECISION NOT NULL,
    description VARCHAR(120),
    CONSTRAINT fk_grade_scales_department_id FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT
);

CREATE TABLE evaluations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    evaluator_user_id BIGINT NOT NULL,
    evaluator_type VARCHAR(40) NOT NULL,
    total_weighted_score DOUBLE PRECISION NOT NULL,
    letter_grade VARCHAR(10) NOT NULL,
    comments TEXT,
    recommendation VARCHAR(60),
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    published BOOLEAN NOT NULL DEFAULT FALSE,
    published_at TIMESTAMP,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (project_id, evaluator_user_id),
    CONSTRAINT fk_evaluations_project_id FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_evaluations_evaluator_user_id FOREIGN KEY (evaluator_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE evaluation_scores (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    evaluation_id BIGINT NOT NULL,
    criteria_id BIGINT NOT NULL,
    score DOUBLE PRECISION NOT NULL,
    max_score DOUBLE PRECISION NOT NULL,
    remarks VARCHAR(255),
    CONSTRAINT fk_evaluation_scores_evaluation_id FOREIGN KEY (evaluation_id) REFERENCES evaluations(id) ON DELETE RESTRICT,
    CONSTRAINT fk_evaluation_scores_criteria_id FOREIGN KEY (criteria_id) REFERENCES evaluation_criteria(id) ON DELETE RESTRICT
);

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    recipient_user_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    category VARCHAR(50) NOT NULL,
    link_url VARCHAR(255),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_recipient_user_id FOREIGN KEY (recipient_user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE INDEX idx_notifications_user_read ON notifications(recipient_user_id, is_read, created_at DESC);

CREATE TABLE audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT,
    actor_email VARCHAR(160),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80),
    details TEXT,
    ip_address VARCHAR(60),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_logs_actor_user_id FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX idx_audit_created_at ON audit_logs(created_at DESC);

CREATE TABLE system_settings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    setting_key VARCHAR(120) NOT NULL UNIQUE,
    setting_value VARCHAR(500) NOT NULL,
    description VARCHAR(500),
    updated_by_user_id BIGINT,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_system_settings_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES users(id) ON DELETE SET NULL
);
