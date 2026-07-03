package com.global.lms.service;

import com.global.lms.dto.CreateReviewRequest;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.PagedResponse;
import com.global.lms.dto.ReviewResponse;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Review;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.DuplicateResourceException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.ReviewMapper;
import com.global.lms.repository.CourseRepository;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.ReviewRepository;
import com.global.lms.repository.UserRepository;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ReviewMapper reviewMapper;

    public ReviewResponse createReview(Long courseId,
                                       CreateReviewRequest request,
                                       CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = getStudentOrThrow(currentUser);

        Course course = getCourseOrThrow(courseId);

        validateReviewCreationAccess(course, student.getId());

        if (reviewRepository.existsByStudentIdAndCourseId(student.getId(), courseId)) {
            throw new DuplicateResourceException("You have already reviewed this course");
        }

        Review review = new Review();
        review.setStudent(student);
        review.setCourse(course);
        review.setRating(request.getRating());
        review.setComment(normalize(request.getComment()));
        review.setCreatedAt(now());
        review.setUpdatedAt(now());

        Review savedReview = reviewRepository.save(review);

        updateCourseRatingAfterCreate(course, request.getRating());

        return reviewMapper.toResponse(savedReview);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReviewResponse> getCourseReviews(Long courseId,
                                                          CustomUserDetails currentUser,
                                                          int page,
                                                          int size) {
        Course course = getCourseOrThrow(courseId);

        validateReviewsReadAccess(course, currentUser);

        Pageable pageable = PageRequest.of(page, size);
        Page<Review> reviewsPage = reviewRepository.findByCourseIdOrderByCreatedAtDesc(courseId, pageable);

        return new PagedResponse<>(
                reviewsPage.getContent().stream()
                        .map(reviewMapper::toResponse)
                        .toList(),
                reviewsPage.getNumber(),
                reviewsPage.getSize(),
                reviewsPage.getTotalElements(),
                reviewsPage.getTotalPages(),
                reviewsPage.isLast()
        );
    }

    public MessageResponse deleteMyReview(Long courseId,
                                          CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = getStudentOrThrow(currentUser);

        Course course = getCourseOrThrow(courseId);

        Review review = reviewRepository.findByStudentIdAndCourseId(student.getId(), courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));

        reviewRepository.delete(review);

        updateCourseRatingAfterDelete(course, review.getRating());

        return new MessageResponse("Your review has been deleted successfully");
    }

    public MessageResponse deleteReviewByAdmin(Long reviewId,
                                               CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        Review review = getReviewOrThrow(reviewId);

        Course course = review.getCourse();
        Integer rating = review.getRating();

        reviewRepository.delete(review);

        updateCourseRatingAfterDelete(course, rating);

        return new MessageResponse("Review has been deleted successfully");
    }

    private Review getReviewOrThrow(Long reviewId) {
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
    }

    private Course getCourseOrThrow(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    private User getStudentOrThrow(CustomUserDetails currentUser) {
        return userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }

    private void validateReviewCreationAccess(Course course, Long studentId) {
        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseId(studentId, course.getId());

        if (!isEnrolled) {
            throw new BadRequestException("You must enroll in the course to review it");
        }

        if (course.getStatus() == CourseStatus.DRAFT) {
            throw new BadRequestException("This course is temporarily under review and reviews are not available right now");
        }

        if (course.getStatus() != CourseStatus.PUBLISHED && course.getStatus() != CourseStatus.ARCHIVED) {
            throw new BadRequestException("Reviews are available only for published or enrolled courses");
        }
    }

    private void validateReviewsReadAccess(Course course, CustomUserDetails currentUser) {
        Role role = currentUser.getUser().getRole();

        if (role == Role.ADMIN) {
            return;
        }

        if (role == Role.INSTRUCTOR && course.getInstructor().getId().equals(currentUser.getId())) {
            return;
        }

        if (role == Role.STUDENT) {
            if (course.getStatus() == CourseStatus.PUBLISHED) {
                return;
            }

            if (course.getStatus() == CourseStatus.ARCHIVED &&
                    enrollmentRepository.existsByStudentIdAndCourseId(currentUser.getId(), course.getId())) {
                return;
            }
        }

        throw new AccessDeniedException("You are not allowed to view reviews for this course");
    }

    private void updateCourseRatingAfterCreate(Course course, int newRating) {
        int oldCount = course.getReviewCount() == null ? 0 : course.getReviewCount();
        BigDecimal oldAverage = course.getAverageRating() == null ? BigDecimal.ZERO : course.getAverageRating();

        BigDecimal total = oldAverage.multiply(BigDecimal.valueOf(oldCount))
                .add(BigDecimal.valueOf(newRating));

        int newCount = oldCount + 1;

        BigDecimal newAverage = total.divide(BigDecimal.valueOf(newCount), 2, RoundingMode.HALF_UP);

        course.setReviewCount(newCount);
        course.setAverageRating(newAverage);
        course.setUpdatedAt(now());

        courseRepository.save(course);
    }

    private void updateCourseRatingAfterDelete(Course course, int deletedRating) {
        int oldCount = course.getReviewCount() == null ? 0 : course.getReviewCount();
        BigDecimal oldAverage = course.getAverageRating() == null ? BigDecimal.ZERO : course.getAverageRating();

        if (oldCount <= 1) {
            course.setReviewCount(0);
            course.setAverageRating(BigDecimal.ZERO);
            course.setUpdatedAt(now());
            courseRepository.save(course);
            return;
        }

        BigDecimal total = oldAverage.multiply(BigDecimal.valueOf(oldCount))
                .subtract(BigDecimal.valueOf(deletedRating));

        int newCount = oldCount - 1;

        BigDecimal newAverage = total.divide(BigDecimal.valueOf(newCount), 2, RoundingMode.HALF_UP);

        course.setReviewCount(newCount);
        course.setAverageRating(newAverage);
        course.setUpdatedAt(now());

        courseRepository.save(course);
    }

    private void validateStudent(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can perform this action");
        }
    }

    private void validateAdmin(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admins can perform this action");
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}