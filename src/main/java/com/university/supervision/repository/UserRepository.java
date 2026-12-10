package com.university.supervision.repository;

import com.university.supervision.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"department", "roles"})
    @Query("select distinct u from User u join u.roles r "
            + "where u.approvalStatus = :status "
            + "and r.name in ('DEPARTMENT_HEAD', 'ADVISOR', 'EXAMINER') "
            + "order by u.createdAt desc")
    List<User> findPendingStaffRegistrations(@Param("status") String status);

    @EntityGraph(attributePaths = {"department", "roles"})
    @Query("select distinct u from User u join u.roles r "
            + "where u.approvalStatus = :status "
            + "and u.department.id = :departmentId "
            + "and r.name = 'STUDENT' "
            + "order by u.createdAt desc")
    List<User> findPendingStudentRegistrationsByDepartment(
            @Param("status") String status,
            @Param("departmentId") Long departmentId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"department"})
    List<User> findByApprovalStatusOrderByCreatedAtDesc(String approvalStatus);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"department"})
    List<User> findByApprovalStatusAndDepartmentIdOrderByCreatedAtDesc(
            String approvalStatus, Long departmentId);

    List<User> findByDepartmentId(Long departmentId);

    long countByActiveTrue();

    @Override
    @EntityGraph(attributePaths = {"roles", "department"})
    Page<User> findAll(Specification<User> spec, Pageable pageable);
}