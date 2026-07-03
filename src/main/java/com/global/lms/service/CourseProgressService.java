package com.global.lms.service;

import com.global.lms.dto.CourseProgressResponse;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseProgress;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.repository.*;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class CourseProgressService {

    private final CourseProgressRepository courseProgressRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final QuizRepository quizRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    public CourseProgressResponse getCourseProgress(Long courseId, CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = getStudentOrThrow(currentUser);

        Course course = getCourseOrThrow(courseId);

        validateProgressAccess(course, student.getId());

        CourseProgress progress = refreshProgress(student, course);

        return toResponse(progress);
    }

    public CourseProgress createInitialProgress(User student, Course course) {
        if (courseProgressRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            return courseProgressRepository.findByStudentIdAndCourseId(student.getId(), course.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Course progress not found"));
        }

        CourseProgress progress = new CourseProgress();
        progress.setStudent(student);
        progress.setCourse(course);
        progress.setCompletedLessonsCount(0);

        int totalLessonsCount = Math.toIntExact(lessonRepository.countBySectionCourseId(course.getId()));
        progress.setTotalLessonsCount(totalLessonsCount);
        progress.setProgressPercentage(BigDecimal.ZERO);
        progress.setCompleted(false);
        progress.setUpdatedAt(now());

        return courseProgressRepository.save(progress);
    }

    public CourseProgress refreshProgress(User student, Course course) {
        CourseProgress progress = courseProgressRepository.findByStudentIdAndCourseId(student.getId(), course.getId())
                .orElseGet(() -> createInitialProgress(student, course));

        int totalLessonsCount = Math.toIntExact(lessonRepository.countBySectionCourseId(course.getId()));
        int completedLessonsCount = Math.toIntExact(
                lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(student.getId(), course.getId())
        );

        BigDecimal progressPercentage = calculatePercentage(completedLessonsCount, totalLessonsCount);

        progress.setTotalLessonsCount(totalLessonsCount);
        progress.setCompletedLessonsCount(completedLessonsCount);
        progress.setProgressPercentage(progressPercentage);
        progress.setTotalLessonsCount(totalLessonsCount);
        progress.setCompletedLessonsCount(completedLessonsCount);
        progress.setProgressPercentage(progressPercentage);

        long totalQuizzesCount = quizRepository.countBySectionCourseId(course.getId());

        long passedQuizzesCount = quizSubmissionRepository
                .countPassedQuizzesByStudentIdAndCourseId(student.getId(), course.getId());

        boolean lessonsCompleted = totalLessonsCount > 0 && completedLessonsCount >= totalLessonsCount;
        boolean quizzesCompleted = passedQuizzesCount >= totalQuizzesCount;
        boolean courseCompleted = lessonsCompleted && quizzesCompleted;

        progress.setCompleted(courseCompleted);
        progress.setUpdatedAt(now());

        CourseProgress savedProgress = courseProgressRepository.save(progress);

        return savedProgress;
    }

    private BigDecimal calculatePercentage(int completedLessonsCount, int totalLessonsCount) {
        if (totalLessonsCount == 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal percentage = BigDecimal.valueOf(completedLessonsCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalLessonsCount), 2, RoundingMode.HALF_UP);

        return percentage.min(BigDecimal.valueOf(100));
    }

    private void validateProgressAccess(Course course, Long studentId) {
        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseId(studentId, course.getId());

        if (!isEnrolled) {
            throw new BadRequestException("You must enroll in the course to view your progress");
        }

        if (course.getStatus() == CourseStatus.DRAFT) {
            throw new BadRequestException(
                    "This course is temporarily under review and progress is not available right now."
            );
        }

        if (course.getStatus() != CourseStatus.PUBLISHED &&
                course.getStatus() != CourseStatus.ARCHIVED) {
            throw new BadRequestException("Progress is available only for your enrolled courses");
        }
    }

    private void validateStudent(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can view course progress");
        }
    }

    private CourseProgressResponse toResponse(CourseProgress progress) {
        CourseProgressResponse response = new CourseProgressResponse();
        response.setCourseId(progress.getCourse().getId());
        response.setStudentId(progress.getStudent().getId());
        response.setCompletedLessonsCount(progress.getCompletedLessonsCount());
        response.setTotalLessonsCount(progress.getTotalLessonsCount());
        response.setProgressPercentage(progress.getProgressPercentage());
        response.setCompleted(progress.isCompleted());
        return response;
    }

    private Course getCourseOrThrow(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    private User getStudentOrThrow(CustomUserDetails currentUser) {
        return userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }
}