package com.university.supervision.repository;

import com.university.supervision.entity.TeamMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface TeamMembershipRepository extends JpaRepository<TeamMembership, Long> {
    List<TeamMembership> findByTeamIdAndActiveTrueOrderByJoinedAtAsc(Long teamId);
    long countByTeamIdAndActiveTrue(Long teamId);
    Optional<TeamMembership> findByTeamIdAndStudentId(Long teamId, Long studentId);

    @Query("SELECT tm FROM TeamMembership tm JOIN FETCH tm.team t WHERE tm.student.id = :studentId AND tm.active = true AND t.academicYear.id = :academicYearId")
    Optional<TeamMembership> findActiveByStudentAndAcademicYear(@Param("studentId") Long studentId, @Param("academicYearId") Long academicYearId);

    @Query("SELECT tm FROM TeamMembership tm JOIN FETCH tm.team t WHERE tm.student.id = :studentId AND tm.active = true ORDER BY tm.joinedAt DESC")
    List<TeamMembership> findActiveByStudentId(@Param("studentId") Long studentId);
}
