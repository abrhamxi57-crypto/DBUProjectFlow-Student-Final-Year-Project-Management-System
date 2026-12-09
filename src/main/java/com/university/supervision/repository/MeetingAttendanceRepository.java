package com.university.supervision.repository;

import com.university.supervision.entity.MeetingAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MeetingAttendanceRepository extends JpaRepository<MeetingAttendance, Long> {
    List<MeetingAttendance> findByMeetingId(Long meetingId);
    Optional<MeetingAttendance> findByMeetingIdAndStudentId(Long meetingId, Long studentId);
}
