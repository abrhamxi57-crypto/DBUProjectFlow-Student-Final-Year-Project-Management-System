package com.university.supervision.repository;

import com.university.supervision.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByDepartmentId(Long departmentId);
    long countByActiveTrue();

    @Override
    @EntityGraph(attributePaths = {"roles", "department"})
    Page<User> findAll(Specification<User> spec, Pageable pageable);
}
