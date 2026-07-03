package com.global.lms.repository;

import com.global.lms.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    List<Lesson> findBySectionIdOrderByOrderIndexAsc(Long sectionId);

    List<Lesson> findBySectionId(Long sectionId);

    Optional<Lesson> findTopBySectionIdOrderByOrderIndexDesc(Long sectionId);

    boolean existsBySectionIdAndTitleIgnoreCase(Long sectionId, String title);

    boolean existsBySectionIdAndTitleIgnoreCaseAndIdNot(Long sectionId, String title, Long id);

    boolean existsBySectionId(Long sectionId);

    List<Lesson> findBySectionCourseId(Long courseId);

    long countBySectionCourseId(Long courseId);

    long countBySectionId(Long sectionId);

    long countBySectionCourseInstructorId(Long instructorId);
}