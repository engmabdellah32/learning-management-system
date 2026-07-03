package com.global.lms.repository;

import com.global.lms.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    Optional<Review> findByStudentIdAndCourseId(Long studentId, Long courseId);

    Page<Review> findByCourseIdOrderByCreatedAtDesc(Long courseId, Pageable pageable);

    long countByCourseId(Long courseId);

    @Query("select coalesce(avg(r.rating), 0) from Review r")
    BigDecimal calculateAverageRating();

    long countByCourseInstructorId(Long instructorId);

    @Query("select coalesce(avg(r.rating), 0) from Review r where r.course.instructor.id = :instructorId")
    BigDecimal calculateAverageRatingByInstructorId(@Param("instructorId") Long instructorId);

    @Query("select coalesce(avg(r.rating), 0) from Review r where r.course.id = :courseId")
    BigDecimal calculateAverageRatingByCourseId(@Param("courseId") Long courseId);

    long countByStudentId(Long studentId);
}