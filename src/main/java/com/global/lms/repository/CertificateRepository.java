package com.global.lms.repository;

import com.global.lms.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    Optional<Certificate> findByStudentIdAndCourseId(Long studentId, Long courseId);

    List<Certificate> findByStudentIdOrderByIssuedAtDesc(Long studentId);

    Optional<Certificate> findByIdAndStudentId(Long certificateId, Long studentId);
}