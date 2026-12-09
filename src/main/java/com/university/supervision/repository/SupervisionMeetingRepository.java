package com.university.supervision.repository;

import com.university.supervision.entity.SupervisionMeeting;
import com.university.supervision.enums.MeetingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface SupervisionMeetingRepository extends JpaRepository<SupervisionMeeting, Long> {
    List<SupervisionMeeting> findByProjectIdOrderByMeetingDateDescStartTimeDesc(Long projectId);
    List<SupervisionMeeting> findByAdvisorIdOrderByMeetingDateDescStartTimeDesc(Long advisorId);
    List<SupervisionMeeting> findByProjectDepartmentIdOrderByMeetingDateDescStartTimeDesc(Long departmentId);
    List<SupervisionMeeting> findByAdvisorIdAndMeetingDateGreaterThanEqualAndStatusInOrderByMeetingDateAscStartTimeAsc(
            Long advisorId, LocalDate fromDate, List<MeetingStatus> statuses);
    List<SupervisionMeeting> findByProjectIdAndMeetingDateGreaterThanEqualAndStatusInOrderByMeetingDateAscStartTimeAsc(
            Long projectId, LocalDate fromDate, List<MeetingStatus> statuses);
}
