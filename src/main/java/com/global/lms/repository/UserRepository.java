package com.global.lms.repository;

import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailAndActiveTrue(String email);

    Optional<User> findByIdAndActiveTrue(Long id);

    Page<User> findAllByActive(boolean active, Pageable pageable);

    Page<User> findAllByRole(Role role, Pageable pageable);

    Page<User> findAllByActiveAndRole(boolean active, Role role, Pageable pageable);

    long countByActiveTrue();

    long countByActiveFalse();

    long countByRole(Role role);
}