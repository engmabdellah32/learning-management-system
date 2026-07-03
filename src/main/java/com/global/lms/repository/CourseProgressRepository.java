package com.global.lms.repository;

import com.global.lms.entity.CourseProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface CourseProgressRepository extends JpaRepository<CourseProgress, Long> {

    Optional<CourseProgress> findByStudentIdAndCourseId(Long studentId, Long courseId);

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    long countByCompletedTrue();

    long countByStudentIdAndCompletedTrue(Long studentId);

    long countByStudentIdAndCompletedFalse(Long studentId);

    @Query("select coalesce(avg(cp.progressPercentage), 0) from CourseProgress cp where cp.student.id = :studentId")
    BigDecimal calculateAverageProgressByStudentId(@Param("studentId") Long studentId);
}