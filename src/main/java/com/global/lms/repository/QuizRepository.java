package com.global.lms.repository;

import com.global.lms.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    boolean existsBySectionId(Long sectionId);

    Optional<Quiz> findBySectionId(Long sectionId);

    long countBySectionCourseInstructorId(Long instructorId);

    long countBySectionCourseId(Long courseId);
}