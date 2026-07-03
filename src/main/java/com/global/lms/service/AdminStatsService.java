package com.global.lms.service;

import com.global.lms.dto.*;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Role;
import com.global.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminStatsService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final LessonRepository lessonRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final ChoiceRepository choiceRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final ReviewRepository reviewRepository;

    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(
                buildUserStats(),
                buildCourseStats(),
                buildLearningStats(),
                buildQuizStats(),
                buildReviewStats()
        );
    }

    private UserStatsResponse buildUserStats() {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByActiveTrue();
        long inactiveUsers = userRepository.countByActiveFalse();

        return new UserStatsResponse(
                totalUsers,
                activeUsers,
                inactiveUsers,
                userRepository.countByRole(Role.ADMIN),
                userRepository.countByRole(Role.INSTRUCTOR),
                userRepository.countByRole(Role.STUDENT)
        );
    }

    private CourseStatsResponse buildCourseStats() {
        return new CourseStatsResponse(
                courseRepository.count(),
                courseRepository.countByStatus(CourseStatus.PUBLISHED),
                courseRepository.countByStatus(CourseStatus.DRAFT),
                courseRepository.countByStatus(CourseStatus.ARCHIVED)
        );
    }

    private LearningStatsResponse buildLearningStats() {
        return new LearningStatsResponse(
                sectionRepository.count(),
                lessonRepository.count(),
                enrollmentRepository.count(),
                lessonCompletionRepository.count(),
                courseProgressRepository.countByCompletedTrue()
        );
    }

    private QuizStatsResponse buildQuizStats() {
        long totalSubmissions = quizSubmissionRepository.count();
        long passedSubmissions = quizSubmissionRepository.countByPassedTrue();
        long failedSubmissions = quizSubmissionRepository.countByPassedFalse();

        BigDecimal passRate = calculatePercentage(passedSubmissions, totalSubmissions);

        return new QuizStatsResponse(
                quizRepository.count(),
                questionRepository.count(),
                choiceRepository.count(),
                totalSubmissions,
                passedSubmissions,
                failedSubmissions,
                passRate
        );
    }

    private ReviewStatsResponse buildReviewStats() {
        BigDecimal averageRating = reviewRepository.calculateAverageRating()
                .setScale(2, RoundingMode.HALF_UP);

        return new ReviewStatsResponse(
                reviewRepository.count(),
                averageRating
        );
    }

    private BigDecimal calculatePercentage(long part, long total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return BigDecimal.valueOf(part)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }
}