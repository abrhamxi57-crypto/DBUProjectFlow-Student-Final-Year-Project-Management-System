package com.university.supervision.repository;

import com.university.supervision.entity.TeamInvitation;
import com.university.supervision.enums.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeamInvitationRepository extends JpaRepository<TeamInvitation, Long> {
    List<TeamInvitation> findByInvitedStudentIdAndStatusOrderByCreatedAtDesc(Long studentId, InvitationStatus status);
    List<TeamInvitation> findByTeamIdOrderByCreatedAtDesc(Long teamId);
    boolean existsByTeamIdAndInvitedStudentIdAndStatus(Long teamId, Long invitedStudentId, InvitationStatus status);
}
