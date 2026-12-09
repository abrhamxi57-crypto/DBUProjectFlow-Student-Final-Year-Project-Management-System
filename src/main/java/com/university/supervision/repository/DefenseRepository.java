package com.university.supervision.repository;

import com.university.supervision.entity.Defense;
import com.university.supervision.enums.DefenseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface DefenseRepository extends JpaRepository<Defense, Long> {
    List<Defense> findByProjectIdOrderByDefenseDateDesc(Long projectId);
    List<Defense> findByProjectDepartmentIdOrderByDefenseDateAscStartTimeAsc(Long departmentId);
    List<Defense> findByProjectDepartmentIdAndDefenseDateGreaterThanEqualAndStatusOrderByDefenseDateAscStartTimeAsc(
            Long departmentId, LocalDate fromDate, DefenseStatus status);

    @Query("SELECT d FROM Defense d WHERE d.defenseRoom.id = :roomId AND d.defenseDate = :date " +
           "AND d.status = 'SCHEDULED' AND d.id <> :excludeId " +
           "AND d.startTime < :endTime AND d.endTime > :startTime")
    List<Defense> findConflictingRoomDefenses(@Param("roomId") Long roomId,
                                              @Param("date") LocalDate date,
                                              @Param("startTime") LocalTime startTime,
                                              @Param("endTime") LocalTime endTime,
                                              @Param("excludeId") Long excludeId);

    @Query("SELECT d FROM Defense d JOIN ExaminerAssignment ea ON ea.project.id = d.project.id " +
           "WHERE ea.examiner.id IN :examinerIds AND ea.active = true " +
           "AND d.defenseDate = :date AND d.status = 'SCHEDULED' " +
           "AND d.id <> :excludeId " +
           "AND d.startTime < :endTime AND d.endTime > :startTime")
    List<Defense> findConflictingExaminerDefenses(@Param("examinerIds") List<Long> examinerIds,
                                                  @Param("date") LocalDate date,
                                                  @Param("startTime") LocalTime startTime,
                                                  @Param("endTime") LocalTime endTime,
                                                  @Param("excludeId") Long excludeId);
}
