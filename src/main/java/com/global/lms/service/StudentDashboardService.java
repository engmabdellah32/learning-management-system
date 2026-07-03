package com.global.lms.service;

import com.global.lms.dto.StudentCourseStatsResponse;
import com.global.lms.dto.StudentStatsResponse;
import com.global.lms.entity.*;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class StudentDashboardService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final LessonRepository lessonRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final QuizRepository quizRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final ReviewRepository reviewRepository;
    private final CourseProgressService courseProgressService;

    @Transactional(readOnly = true)
    public StudentStatsResponse getMyStats(CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        return buildStudentStats(student);
    }

    public StudentStatsResponse getStatsByStudentId(Long studentId,
                                                    CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        User student = userRepository.findByIdAndActiveTrue(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        if (student.getRole() != Role.STUDENT) {
            throw new BadRequestException("User is not a student");
        }

        return buildStudentStats(student);
    }

    public StudentCourseStatsResponse getMyCourseStats(Long courseId,
                                                       CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        validateStudentCourseStatsAccess(course, student.getId());

        return buildStudentCourseStats(student, course);
    }

    public StudentCourseStatsResponse getCourseStatsByStudentId(Long studentId,
                                                                Long courseId,
                                                                CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        User student = userRepository.findByIdAndActiveTrue(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        if (student.getRole() != Role.STUDENT) {
            throw new BadRequestException("User is not a student");
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        validateStudentCourseStatsAccess(course, student.getId());

        return buildStudentCourseStats(student, course);
    }


    private StudentStatsResponse buildStudentStats(User student) {
        Long studentId = student.getId();

        BigDecimal averageProgress = courseProgressRepository
                .calculateAverageProgressByStudentId(studentId)
                .setScale(2, RoundingMode.HALF_UP);

        return new StudentStatsResponse(
                studentId,
                student.getFullName(),
                enrollmentRepository.countByStudentId(studentId),
                courseProgressRepository.countByStudentIdAndCompletedTrue(studentId),
                courseProgressRepository.countByStudentIdAndCompletedFalse(studentId),
                averageProgress,
                lessonCompletionRepository.countByStudentId(studentId),
                quizSubmissionRepository.countByStudentId(studentId),
                quizSubmissionRepository.countByStudentIdAndPassedTrue(studentId),
                quizSubmissionRepository.countByStudentIdAndPassedFalse(studentId),
                reviewRepository.countByStudentId(studentId)
        );
    }

    private StudentCourseStatsResponse buildStudentCourseStats(User student, Course course) {
        CourseProgress progress = courseProgressService.refreshProgress(student, course);

        Long courseId = course.getId();

        long totalQuizzes = quizRepository.countBySectionCourseId(courseId);
        long passedQuizzes = quizSubmissionRepository
                .countPassedQuizzesByStudentIdAndCourseId(student.getId(), courseId);

        Long nextLessonId = getNextLessonId(courseId, student.getId());

        return new StudentCourseStatsResponse(
                student.getId(),
                student.getFullName(),
                course.getId(),
                course.getTitle(),
                course.getStatus(),
                progress.getTotalLessonsCount(),
                progress.getCompletedLessonsCount(),
                totalQuizzes,
                passedQuizzes,
                progress.getProgressPercentage(),
                progress.isCompleted(),
                nextLessonId
        );
    }

    private void validateAdmin(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admins can view student stats by id");
        }
    }

    private Long getNextLessonId(Long courseId, Long studentId) {
        List<Lesson> lessons = lessonRepository.findBySectionCourseId(courseId)
                .stream()
                .sorted(java.util.Comparator
                        .comparing((Lesson lesson) -> lesson.getSection().getOrderIndex())
                        .thenComparing(Lesson::getOrderIndex))
                .toList();

        Map<Long, LocalDateTime> completedLessonsMap = lessonCompletionRepository
                .findByStudentIdAndLessonSectionCourseId(studentId, courseId)
                .stream()
                .collect(Collectors.toMap(
                        completion -> completion.getLesson().getId(),
                        LessonCompletion::getCompletedAt
                ));

        return lessons.stream()
                .filter(lesson -> !completedLessonsMap.containsKey(lesson.getId()))
                .map(Lesson::getId)
                .findFirst()
                .orElse(null);
    }

    private void validateStudentCourseStatsAccess(Course course, Long studentId) {
        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseId(studentId, course.getId());

        if (!isEnrolled) {
            throw new BadRequestException("You must enroll in the course to view your stats");
        }

        if (course.getStatus() == CourseStatus.DRAFT) {
            throw new BadRequestException(
                    "This course is temporarily under review and stats are not available right now"
            );
        }

        if (course.getStatus() != CourseStatus.PUBLISHED &&
                course.getStatus() != CourseStatus.ARCHIVED) {
            throw new BadRequestException("Stats are available only for published or enrolled courses");
        }
    }

    private void validateStudent(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can view these stats");
        }
    }
}