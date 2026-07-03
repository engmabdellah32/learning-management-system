package com.global.lms.repository;

import com.global.lms.entity.Section;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SectionRepository extends JpaRepository<Section, Long> {

    List<Section> findByCourseIdOrderByOrderIndexAsc(Long courseId);

    Optional<Section> findTopByCourseIdOrderByOrderIndexDesc(Long courseId);

    boolean existsByCourseIdAndTitleIgnoreCase(Long courseId, String title);

    boolean existsByCourseIdAndTitleIgnoreCaseAndIdNot(Long courseId, String title, Long id);

    List<Section> findByCourseId(Long courseId);

    boolean existsByCourseId(Long courseId);

    Optional<Section> findByCourseIdAndOrderIndex(Long courseId, Integer orderIndex);

    long countByCourseInstructorId(Long instructorId);

    long countByCourseId(Long courseId);
}