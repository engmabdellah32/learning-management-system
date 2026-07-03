package com.global.lms.repository;

import com.global.lms.entity.QuizSubmission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {

    boolean existsByQuizId(Long quizId);

    int countByStudentIdAndQuizId(Long studentId, Long quizId);

    Optional<QuizSubmission> findTopByStudentIdAndQuizIdOrderByScoreDescSubmittedAtDesc(Long studentId, Long quizId);

    boolean existsByStudentIdAndQuizIdAndPassedTrue(Long studentId, Long quizId);

    List<QuizSubmission> findByStudentIdAndQuizIdOrderByAttemptNumberAsc(Long studentId, Long quizId);

    Page<QuizSubmission> findByQuizId(Long quizId, Pageable pageable);

    List<QuizSubmission> findByStudentIdAndQuizId(Long studentId, Long quizId);

    void deleteByStudentIdAndQuizId(Long studentId, Long quizId);

    long countByPassedTrue();

    long countByPassedFalse();

    long countByQuizSectionCourseInstructorId(Long instructorId);

    long countByQuizSectionCourseInstructorIdAndPassedTrue(Long instructorId);

    long countByQuizSectionCourseInstructorIdAndPassedFalse(Long instructorId);

    long countByQuizSectionCourseId(Long courseId);

    long countByQuizSectionCourseIdAndPassedTrue(Long courseId);

    long countByQuizSectionCourseIdAndPassedFalse(Long courseId);

    @Query("""
        select count(distinct s.quiz.id)
        from QuizSubmission s
        where s.student.id = :studentId
          and s.quiz.section.course.id = :courseId
          and s.passed = true
        """)
    long countPassedQuizzesByStudentIdAndCourseId(@Param("studentId") Long studentId,
                                                  @Param("courseId") Long courseId);

    long countByStudentId(Long studentId);

    long countByStudentIdAndPassedTrue(Long studentId);

    long countByStudentIdAndPassedFalse(Long studentId);
}