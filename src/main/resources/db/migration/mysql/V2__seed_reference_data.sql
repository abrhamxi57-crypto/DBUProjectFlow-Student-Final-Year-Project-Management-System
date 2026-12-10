-- V2: Reference Data (Roles, Permissions, DBU Computing College 5 Departments, Settings, Default Criteria & Grade Scales)
INSERT INTO roles (name, description) VALUES
('ADMIN', 'System Administrator with full platform and governance privileges'),
('DEPARTMENT_HEAD', 'Head of an academic department within DBU College of Computing'),
('STUDENT', 'Eligible final-year computing undergraduate student'),
('ADVISOR', 'Academic faculty advisor supervising final-year project teams'),
('EXAMINER', 'Internal or external project defense examiner');

INSERT INTO permissions (code, description) VALUES
('USER_MANAGE', 'Create, update, deactivate users and assign roles'),
('SYSTEM_CONFIGURE', 'Manage system settings, academic years, and audit logs'),
('DEPARTMENT_GOVERN', 'Approve teams, assign advisors/examiners, schedule defenses, publish grades'),
('PROPOSAL_SUBMIT', 'Create and submit project proposals'),
('PROPOSAL_REVIEW', 'Review and approve or request revisions on proposals'),
('SUPERVISION_MANAGE', 'Schedule meetings, track attendance, review milestones'),
('EVALUATION_SCORE', 'Submit defense and project evaluation scores');

INSERT INTO departments (code, name, description, team_formation_deadline, examiner_identities_released, active) VALUES
('CS', 'Department of Computer Science', 'Foundational computing, algorithms, artificial intelligence, and distributed systems.', '2026-12-31', FALSE, TRUE),
('IT', 'Department of Information Technology', 'Enterprise networking, cloud infrastructure, cybersecurity, and IT service management.', '2026-12-31', FALSE, TRUE),
('SE', 'Department of Software Engineering', 'Large-scale software architecture, DevOps, formal verification, and agile delivery.', '2026-12-31', FALSE, TRUE),
('IS', 'Department of Information Systems', 'Enterprise resource systems, business intelligence, and organizational data management.', '2026-12-31', FALSE, TRUE),
('DS', 'Department of Data Science & Cybersecurity', 'Applied machine learning, big data engineering, digital forensics, and network defense.', '2026-12-31', FALSE, TRUE);

INSERT INTO academic_programs (department_id, code, name, degree_level, duration_years, active)
SELECT id, CONCAT('BSC-', code), CONCAT('BSc in ', REPLACE(name, 'Department of ', '')), 'BSc', 4, TRUE
FROM departments;

INSERT INTO academic_years (year_code, start_date, end_date, current_year) VALUES
('2025/2026', '2025-10-01', '2026-07-31', FALSE),
('2026/2027', '2026-10-01', '2027-07-31', TRUE);

INSERT INTO semesters (academic_year_id, name, semester_number, start_date, end_date, current_semester)
SELECT id, 'Semester I', 1, '2026-10-01', '2027-02-15', TRUE
FROM academic_years WHERE year_code = '2026/2027'
UNION ALL
SELECT id, 'Semester II', 2, '2027-02-20', '2027-07-31', FALSE
FROM academic_years WHERE year_code = '2026/2027';

INSERT INTO system_settings (setting_key, setting_value, description) VALUES
('institution.name', 'Debre Berhan University â€” College of Computing', 'Official institutional display name'),
('team.min_size', '3', 'Minimum active student members required in a project team'),
('team.max_size', '4', 'Maximum active student members allowed in a project team'),
('plagiarism.max_similarity_percent', '25.0', 'Institutional maximum acceptable similarity threshold percentage'),
('plagiarism.default_provider', 'Manual Institutional Check', 'Default plagiarism verification provider'),
('meeting.default_duration_minutes', '30', 'Standard weekly supervision meeting duration in minutes'),
('meeting.allow_weekends', 'false', 'Whether supervision meetings may be scheduled on Saturday or Sunday'),
('evaluation.advisor_weight_percent', '30.0', 'Default advisor evaluation share when combined with examiner evaluations');

-- Seed 9 default evaluation criteria totaling 100% for every department.
INSERT INTO evaluation_criteria (department_id, name, description, weight_percentage, max_score, sequence_order, active)
SELECT d.id, c.name, c.description, c.weight, 100.0, c.seq, TRUE
FROM departments d
CROSS JOIN (
    SELECT 'Problem Identification' AS name, 'Clarity, relevance, and articulation of the core research/engineering problem' AS description, 10.0 AS weight, 1 AS seq
    UNION ALL SELECT 'Literature Review', 'Depth of background study and comparison with existing solutions', 10.0, 2
    UNION ALL SELECT 'Requirements Analysis', 'Completeness of functional, non-functional, and domain requirements', 10.0, 3
    UNION ALL SELECT 'System Design', 'Quality of architecture, database schema, security model, and UI design', 15.0, 4
    UNION ALL SELECT 'Implementation', 'Working functionality, code quality, modularity, and engineering rigor', 20.0, 5
    UNION ALL SELECT 'Testing', 'Automated test coverage, validation, and verification against requirements', 10.0, 6
    UNION ALL SELECT 'Documentation', 'Clarity, formatting, and completeness of technical documentation', 10.0, 7
    UNION ALL SELECT 'Presentation', 'Delivery clarity, visual aids, and adherence to time limits', 10.0, 8
    UNION ALL SELECT 'Question and Answer Session', 'Technical command and defense responses to examiner inquiries', 5.0, 9
) AS c;

-- Seed configurable grade scales per department (DBU standard scale).
INSERT INTO grade_scales (department_id, letter_grade, min_score, max_score, grade_point, description)
SELECT d.id, g.letter, g.min_s, g.max_s, g.gp, g.descr
FROM departments d
CROSS JOIN (
    SELECT 'A+' AS letter, 90.0 AS min_s, 100.0 AS max_s, 4.00 AS gp, 'Distinction' AS descr
    UNION ALL SELECT 'A', 85.0, 89.99, 4.00, 'Excellent'
    UNION ALL SELECT 'A-', 80.0, 84.99, 3.75, 'Very Good'
    UNION ALL SELECT 'B+', 75.0, 79.99, 3.50, 'Good'
    UNION ALL SELECT 'B', 70.0, 74.99, 3.00, 'Above Average'
    UNION ALL SELECT 'B-', 65.0, 69.99, 2.75, 'Satisfactory'
    UNION ALL SELECT 'C+', 60.0, 64.99, 2.50, 'Fair'
    UNION ALL SELECT 'C', 50.0, 59.99, 2.00, 'Pass'
    UNION ALL SELECT 'D', 40.0, 49.99, 1.00, 'Conditional'
    UNION ALL SELECT 'F', 0.0, 39.99, 0.00, 'Fail'
) AS g;

INSERT INTO defense_rooms (department_id, building, room_number, capacity, equipment, active)
SELECT id, 'Computing Complex', CONCAT(code, '-Lab-201'), 35, 'Projector, Whiteboard, Audio Conferencing', TRUE
FROM departments;