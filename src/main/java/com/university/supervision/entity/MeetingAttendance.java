package com.university.supervision.entity;

import com.university.supervision.enums.AttendanceStatus;
import jakarta.persistence.*;

@Entity
@Table(name = "meeting_attendance", uniqueConstraints = @UniqueConstraint(columnNames = {"meeting_id", "student_id"}))
public class MeetingAttendance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meeting_id", nullable = false)
    private SupervisionMeeting meeting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(name = "attendance_status", nullable = false, length = 30)
    private AttendanceStatus attendanceStatus = AttendanceStatus.PRESENT;

    @Column(length = 255)
    private String remarks;

    public Long getId() { return id; }
    public SupervisionMeeting getMeeting() { return meeting; }
    public void setMeeting(SupervisionMeeting meeting) { this.meeting = meeting; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public AttendanceStatus getAttendanceStatus() { return attendanceStatus; }
    public void setAttendanceStatus(AttendanceStatus attendanceStatus) { this.attendanceStatus = attendanceStatus; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
