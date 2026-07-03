package com.global.lms.service;

import com.global.lms.dto.InstructorCourseStatsResponse;
import com.global.lms.dto.InstructorStatsResponse;
import com.global.lms.entity.Course;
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

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstructorStatsService {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SectionRepository sectionRepository;
    private final LessonRepository lessonRepository;
    private final QuizRepository quizRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    public InstructorStatsResponse getMyStats(CustomUserDetails currentUser) {
        validateInstructor(currentUser);

        User instructor = currentUser.getUser();

        return buildInstructorStats(instructor);
    }


    public InstructorStatsResponse getStatsByInstructorId(Long instructorId,
                                                          CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        User instructor = userRepository.findByIdAndActiveTrue(instructorId)
                .orElseThrow(() -> new ResourceNotFoundException("Instructor not found"));

        if (instructor.getRole() != Role.INSTRUCTOR) {
            throw new BadRequestException("User is not an instructor");
        }

        return buildInstructorStats(instructor);
    }

    public InstructorCourseStatsResponse getCourseStats(Long courseId, CustomUserDetails currentUser) {
        validateInstructor(currentUser);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        if (!course.getInstructor().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You are not allowed to view stats for this course");
        }

        return buildCourseStats(course);
    }

    public InstructorCourseStatsResponse getCourseStatsForAdmin(Long courseId,
                                                                CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        return buildCourseStats(course);
    }


    private InstructorStatsResponse buildInstructorStats(User instructor) {
        Long instructorId = instructor.getId();

        long totalSubmissions = quizSubmissionRepository.countByQuizSectionCourseInstructorId(instructorId);
        long passedSubmissions = quizSubmissionRepository.countByQuizSectionCourseInstructorIdAndPassedTrue(instructorId);
        long failedSubmissions = quizSubmissionRepository.countByQuizSectionCourseInstructorIdAndPassedFalse(instructorId);

        BigDecimal averageRating = reviewRepository.calculateAverageRatingByInstructorId(instructorId)
                .setScale(2, RoundingMode.HALF_UP);

        return new InstructorStatsResponse(
                instructorId,
                instructor.getFullName(),

                courseRepository.countByInstructorId(instructorId),
                courseRepository.countByInstructorIdAndStatus(instructorId, CourseStatus.PUBLISHED),
                courseRepository.countByInstructorIdAndStatus(instructorId, CourseStatus.DRAFT),
                courseRepository.countByInstructorIdAndStatus(instructorId, CourseStatus.ARCHIVED),
                enrollmentRepository.countByCourseInstructorId(instructorId),
                sectionRepository.countByCourseInstructorId(instructorId),
                lessonRepository.countBySectionCourseInstructorId(instructorId),
                quizRepository.countBySectionCourseInstructorId(instructorId),
                totalSubmissions,
                passedSubmissions,
                failedSubmissions,
                calculatePercentage(passedSubmissions, totalSubmissions),
                reviewRepository.countByCourseInstructorId(instructorId),
                averageRating
        );
    }

    private InstructorCourseStatsResponse buildCourseStats(Course course) {
        Long courseId = course.getId();

        long totalSubmissions = quizSubmissionRepository.countByQuizSectionCourseId(courseId);
        long passedSubmissions = quizSubmissionRepository.countByQuizSectionCourseIdAndPassedTrue(courseId);
        long failedSubmissions = quizSubmissionRepository.countByQuizSectionCourseIdAndPassedFalse(courseId);

        BigDecimal averageRating = reviewRepository.calculateAverageRatingByCourseId(courseId)
                .setScale(2, RoundingMode.HALF_UP);

        return new InstructorCourseStatsResponse(
                course.getInstructor().getId(),
                course.getInstructor().getFullName(),
                course.getId(),
                course.getTitle(),
                course.getStatus(),
                enrollmentRepository.countByCourseId(courseId),
                sectionRepository.countByCourseId(courseId),
                lessonRepository.countBySectionCourseId(courseId),
                quizRepository.countBySectionCourseId(courseId),
                totalSubmissions,
                passedSubmissions,
                failedSubmissions,
                calculatePercentage(passedSubmissions, totalSubmissions),
                reviewRepository.countByCourseId(courseId),
                averageRating
        );
    }

    private void validateAdmin(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admins can view instructor stats by id");
        }
    }

    private BigDecimal calculatePercentage(long part, long total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return BigDecimal.valueOf(part)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private void validateInstructor(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.INSTRUCTOR) {
            throw new AccessDeniedException("Only instructors can view these stats");
        }
    }
}