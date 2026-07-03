package com.global.lms.repository;

import com.global.lms.entity.LessonCompletion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonCompletionRepository extends JpaRepository<LessonCompletion, Long> {

    boolean existsByStudentIdAndLessonId(Long studentId, Long lessonId);

    long countByStudentIdAndLessonSectionCourseId(Long studentId, Long courseId);

    List<LessonCompletion> findByStudentIdAndLessonSectionCourseId(Long studentId, Long courseId);

    long countByStudentIdAndLessonSectionId(Long studentId, Long sectionId);

    Optional<LessonCompletion> findByStudentIdAndLessonId(Long studentId, Long lessonId);

    List<LessonCompletion> findByStudentIdAndLessonSectionId(Long studentId, Long sectionId);

    long countByStudentId(Long studentId);
}