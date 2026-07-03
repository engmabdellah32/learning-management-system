package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.CreateReviewRequest;
import com.global.lms.dto.MessageResponse;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private ReviewMapper reviewMapper;

    @InjectMocks
    private ReviewService reviewService;

    @Test
    void createReview_shouldCreateReview_whenStudentIsEnrolledAndCourseIsPublished() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long reviewId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        course.setReviewCount(0);
        course.setAverageRating(BigDecimal.ZERO);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(5);
        request.setComment(" Great course ");

        Review savedReview = new Review();
        savedReview.setId(reviewId);
        savedReview.setStudent(student);
        savedReview.setCourse(course);
        savedReview.setRating(5);
        savedReview.setComment("Great course");

        ReviewResponse reviewResponse = new ReviewResponse();
        reviewResponse.setId(reviewId);
        reviewResponse.setStudentId(studentId);
        reviewResponse.setCourseId(courseId);
        reviewResponse.setRating(5);
        reviewResponse.setComment("Great course");

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(reviewRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(reviewRepository.save(any(Review.class)))
                .thenReturn(savedReview);

        when(reviewMapper.toResponse(savedReview))
                .thenReturn(reviewResponse);

        // act
        ReviewResponse result =
                reviewService.createReview(courseId, request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(reviewId);
        assertThat(result.getCourseId()).isEqualTo(courseId);
        assertThat(result.getStudentId()).isEqualTo(studentId);
        assertThat(result.getRating()).isEqualTo(5);
        assertThat(result.getComment()).isEqualTo("Great course");

        verify(reviewRepository).save(any(Review.class));
        verify(courseRepository).save(course);

        assertThat(course.getReviewCount()).isEqualTo(1);
        assertThat(course.getAverageRating()).isEqualByComparingTo("5.00");
    }

    @Test
    void createReview_shouldCreateReview_whenStudentIsEnrolledAndCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long reviewId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        course.setReviewCount(0);
        course.setAverageRating(BigDecimal.ZERO);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(4);
        request.setComment("Useful course");

        Review savedReview = new Review();
        savedReview.setId(reviewId);
        savedReview.setStudent(student);
        savedReview.setCourse(course);
        savedReview.setRating(4);
        savedReview.setComment("Useful course");

        ReviewResponse reviewResponse = new ReviewResponse();
        reviewResponse.setId(reviewId);
        reviewResponse.setStudentId(studentId);
        reviewResponse.setCourseId(courseId);
        reviewResponse.setRating(4);
        reviewResponse.setComment("Useful course");

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(reviewRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(reviewRepository.save(any(Review.class)))
                .thenReturn(savedReview);

        when(reviewMapper.toResponse(savedReview))
                .thenReturn(reviewResponse);

        // act
        ReviewResponse result =
                reviewService.createReview(courseId, request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(reviewId);
        assertThat(result.getRating()).isEqualTo(4);

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        verify(reviewRepository).save(any(Review.class));
        verify(courseRepository).save(course);

        assertThat(course.getReviewCount()).isEqualTo(1);
        assertThat(course.getAverageRating()).isEqualByComparingTo("4.00");
    }

    @Test
    void createReview_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(5);
        request.setComment("Great course");

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                reviewService.createReview(courseId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must enroll in the course to review it");

        verify(reviewRepository, never()).save(any());
        verify(courseRepository, never()).save(any());
    }

    @Test
    void createReview_shouldThrowBadRequest_whenCourseIsDraft() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(5);
        request.setComment("Great course");

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                reviewService.createReview(courseId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This course is temporarily under review and reviews are not available right now");

        verify(reviewRepository, never()).save(any());
        verify(courseRepository, never()).save(any());
    }

    @Test
    void createReview_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(5);
        request.setComment("Great course");

        // act + assert
        assertThatThrownBy(() ->
                reviewService.createReview(10L, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can perform this action");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(courseRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void createReview_shouldThrowDuplicateResource_whenStudentAlreadyReviewedCourse() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(5);
        request.setComment("Great course");

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(reviewRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                reviewService.createReview(courseId, request, currentUser)
        )
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("You have already reviewed this course");

        verify(reviewRepository, never()).save(any());
        verify(courseRepository, never()).save(any());
    }

    @Test
    void createReview_shouldTrimCommentBeforeSaving() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        course.setReviewCount(0);
        course.setAverageRating(BigDecimal.ZERO);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(5);
        request.setComment("   Excellent course   ");

        Review savedReview = new Review();
        savedReview.setStudent(student);
        savedReview.setCourse(course);
        savedReview.setRating(5);
        savedReview.setComment("Excellent course");

        ReviewResponse reviewResponse = new ReviewResponse();
        reviewResponse.setRating(5);
        reviewResponse.setComment("Excellent course");

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(reviewRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(reviewRepository.save(any(Review.class)))
                .thenReturn(savedReview);

        when(reviewMapper.toResponse(savedReview))
                .thenReturn(reviewResponse);

        ArgumentCaptor<Review> reviewCaptor =
                ArgumentCaptor.forClass(Review.class);

        // act
        reviewService.createReview(courseId, request, currentUser);

        // assert
        verify(reviewRepository).save(reviewCaptor.capture());

        Review reviewToSave = reviewCaptor.getValue();

        assertThat(reviewToSave.getComment()).isEqualTo("Excellent course");
        assertThat(reviewToSave.getRating()).isEqualTo(5);
        assertThat(reviewToSave.getStudent()).isEqualTo(student);
        assertThat(reviewToSave.getCourse()).isEqualTo(course);
        assertThat(reviewToSave.getCreatedAt()).isNotNull();
        assertThat(reviewToSave.getUpdatedAt()).isNotNull();
    }

    @Test
    void createReview_shouldSetCommentToNull_whenCommentIsBlank() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        course.setReviewCount(0);
        course.setAverageRating(BigDecimal.ZERO);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(5);
        request.setComment("     ");

        Review savedReview = new Review();
        savedReview.setStudent(student);
        savedReview.setCourse(course);
        savedReview.setRating(5);
        savedReview.setComment(null);

        ReviewResponse reviewResponse = new ReviewResponse();
        reviewResponse.setRating(5);
        reviewResponse.setComment(null);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(reviewRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(reviewRepository.save(any(Review.class)))
                .thenReturn(savedReview);

        when(reviewMapper.toResponse(savedReview))
                .thenReturn(reviewResponse);

        ArgumentCaptor<Review> reviewCaptor =
                ArgumentCaptor.forClass(Review.class);

        // act
        reviewService.createReview(courseId, request, currentUser);

        // assert
        verify(reviewRepository).save(reviewCaptor.capture());

        Review reviewToSave = reviewCaptor.getValue();

        assertThat(reviewToSave.getComment()).isNull();
    }

    @Test
    void createReview_shouldUpdateCourseAverageRatingCorrectly() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        // Existing course rating:
        // 2 reviews with average 4.00 => total = 8
        // New review rating = 5
        // New total = 13
        // New count = 3
        // New average = 13 / 3 = 4.33
        course.setReviewCount(2);
        course.setAverageRating(new BigDecimal("4.00"));

        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateReviewRequest request = new CreateReviewRequest();
        request.setRating(5);
        request.setComment("Great course");

        Review savedReview = new Review();
        savedReview.setStudent(student);
        savedReview.setCourse(course);
        savedReview.setRating(5);
        savedReview.setComment("Great course");

        ReviewResponse reviewResponse = new ReviewResponse();
        reviewResponse.setRating(5);
        reviewResponse.setComment("Great course");

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(reviewRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(reviewRepository.save(any(Review.class)))
                .thenReturn(savedReview);

        when(reviewMapper.toResponse(savedReview))
                .thenReturn(reviewResponse);

        // act
        reviewService.createReview(courseId, request, currentUser);

        // assert
        verify(courseRepository).save(course);

        assertThat(course.getReviewCount()).isEqualTo(3);
        assertThat(course.getAverageRating()).isEqualByComparingTo("4.33");
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void getCourseReviews_shouldReturnPagedReviews_whenCourseIsPublishedAndCurrentUserIsStudent() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long reviewId = 100L;

        int page = 0;
        int size = 10;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        Review review = new Review();
        review.setId(reviewId);
        review.setStudent(student);
        review.setCourse(course);
        review.setRating(5);
        review.setComment("Great course");

        ReviewResponse reviewResponse = new ReviewResponse();
        reviewResponse.setId(reviewId);
        reviewResponse.setStudentId(studentId);
        reviewResponse.setCourseId(courseId);
        reviewResponse.setRating(5);
        reviewResponse.setComment("Great course");

        PageRequest pageable = PageRequest.of(page, size);
        PageImpl<Review> reviewsPage =
                new PageImpl<>(List.of(review), pageable, 1);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(reviewRepository.findByCourseIdOrderByCreatedAtDesc(courseId, pageable))
                .thenReturn(reviewsPage);

        when(reviewMapper.toResponse(review))
                .thenReturn(reviewResponse);

        // act
        var result = reviewService.getCourseReviews(courseId, currentUser, page, size);

        // assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(reviewId);
        assertThat(result.getContent().get(0).getRating()).isEqualTo(5);

        assertThat(result.getPage()).isEqualTo(0);
        assertThat(result.getSize()).isEqualTo(10);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.isLast()).isTrue();

        verify(reviewRepository).findByCourseIdOrderByCreatedAtDesc(courseId, pageable);
    }

    @Test
    void getCourseReviews_shouldAllowEnrolledStudent_whenCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        int page = 0;
        int size = 10;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        PageRequest pageable = PageRequest.of(page, size);
        PageImpl<Review> reviewsPage =
                new PageImpl<>(List.of(), pageable, 0);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(reviewRepository.findByCourseIdOrderByCreatedAtDesc(courseId, pageable))
                .thenReturn(reviewsPage);

        // act
        var result = reviewService.getCourseReviews(courseId, currentUser, page, size);

        // assert
        assertThat(result.getContent()).isEmpty();

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        verify(reviewRepository).findByCourseIdOrderByCreatedAtDesc(courseId, pageable);
    }

    @Test
    void getCourseReviews_shouldDenyStudent_whenCourseIsArchivedAndStudentIsNotEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                reviewService.getCourseReviews(courseId, currentUser, 0, 10)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view reviews for this course");

        verify(reviewRepository, never())
                .findByCourseIdOrderByCreatedAtDesc(any(), any());
    }

    @Test
    void getCourseReviews_shouldAllowInstructor_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        int page = 0;
        int size = 10;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        PageRequest pageable = PageRequest.of(page, size);
        PageImpl<Review> reviewsPage =
                new PageImpl<>(List.of(), pageable, 0);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(reviewRepository.findByCourseIdOrderByCreatedAtDesc(courseId, pageable))
                .thenReturn(reviewsPage);

        // act
        var result = reviewService.getCourseReviews(courseId, currentUser, page, size);

        // assert
        assertThat(result.getContent()).isEmpty();

        verify(reviewRepository).findByCourseIdOrderByCreatedAtDesc(courseId, pageable);
    }

    @Test
    void getCourseReviews_shouldAllowAdminForAnyCourseStatus() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        int page = 0;
        int size = 10;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(admin);

        PageRequest pageable = PageRequest.of(page, size);
        PageImpl<Review> reviewsPage =
                new PageImpl<>(List.of(), pageable, 0);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(reviewRepository.findByCourseIdOrderByCreatedAtDesc(courseId, pageable))
                .thenReturn(reviewsPage);

        // act
        var result = reviewService.getCourseReviews(courseId, currentUser, page, size);

        // assert
        assertThat(result.getContent()).isEmpty();

        verify(reviewRepository).findByCourseIdOrderByCreatedAtDesc(courseId, pageable);
    }

    @Test
    void getCourseReviews_shouldThrowResourceNotFound_whenCourseDoesNotExist() {
        // arrange
        Long courseId = 10L;
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.STUDENT);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                reviewService.getCourseReviews(courseId, currentUser, 0, 10)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Course not found");

        verifyNoInteractions(reviewRepository);
    }

    @Test
    void deleteMyReview_shouldDeleteReviewAndUpdateRating_whenReviewExists() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        // Existing:
        // count = 3, average = 4.00 => total = 12
        // deleted rating = 5
        // new total = 7
        // new count = 2
        // new average = 3.50
        course.setReviewCount(3);
        course.setAverageRating(new BigDecimal("4.00"));

        Review review = new Review();
        review.setStudent(student);
        review.setCourse(course);
        review.setRating(5);
        review.setComment("Great course");

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(reviewRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(review));

        // act
        MessageResponse response =
                reviewService.deleteMyReview(courseId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Your review has been deleted successfully");

        verify(reviewRepository).delete(review);
        verify(courseRepository).save(course);

        assertThat(course.getReviewCount()).isEqualTo(2);
        assertThat(course.getAverageRating()).isEqualByComparingTo("3.50");
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void deleteMyReview_shouldResetRating_whenDeletedReviewIsLastReview() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        course.setReviewCount(1);
        course.setAverageRating(new BigDecimal("5.00"));

        Review review = new Review();
        review.setStudent(student);
        review.setCourse(course);
        review.setRating(5);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(reviewRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(review));

        // act
        MessageResponse response =
                reviewService.deleteMyReview(courseId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Your review has been deleted successfully");

        verify(reviewRepository).delete(review);
        verify(courseRepository).save(course);

        assertThat(course.getReviewCount()).isEqualTo(0);
        assertThat(course.getAverageRating()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void deleteMyReview_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() ->
                reviewService.deleteMyReview(10L, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can perform this action");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(courseRepository);
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void deleteMyReview_shouldThrowResourceNotFound_whenReviewDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(reviewRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                reviewService.deleteMyReview(courseId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Review not found");

        verify(reviewRepository, never()).delete(any());
        verify(courseRepository, never()).save(any());
    }

    @Test
    void deleteReviewByAdmin_shouldDeleteReviewAndUpdateRating_whenCurrentUserIsAdmin() {
        // arrange
        Long adminId = 1L;
        Long studentId = 2L;
        Long instructorId = 3L;
        Long courseId = 10L;
        Long reviewId = 100L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        // Existing:
        // count = 2, average = 4.00 => total = 8
        // deleted rating = 3
        // new total = 5
        // new count = 1
        // new average = 5.00
        course.setReviewCount(2);
        course.setAverageRating(new BigDecimal("4.00"));

        Review review = new Review();
        review.setId(reviewId);
        review.setStudent(student);
        review.setCourse(course);
        review.setRating(3);
        review.setComment("Good");

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(reviewRepository.findById(reviewId))
                .thenReturn(Optional.of(review));

        // act
        MessageResponse response =
                reviewService.deleteReviewByAdmin(reviewId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Review has been deleted successfully");

        verify(reviewRepository).delete(review);
        verify(courseRepository).save(course);

        assertThat(course.getReviewCount()).isEqualTo(1);
        assertThat(course.getAverageRating()).isEqualByComparingTo("5.00");
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void deleteReviewByAdmin_shouldResetRating_whenDeletedReviewIsLastReview() {
        // arrange
        Long adminId = 1L;
        Long studentId = 2L;
        Long instructorId = 3L;
        Long courseId = 10L;
        Long reviewId = 100L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        course.setReviewCount(1);
        course.setAverageRating(new BigDecimal("3.00"));

        Review review = new Review();
        review.setId(reviewId);
        review.setStudent(student);
        review.setCourse(course);
        review.setRating(3);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(reviewRepository.findById(reviewId))
                .thenReturn(Optional.of(review));

        // act
        MessageResponse response =
                reviewService.deleteReviewByAdmin(reviewId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Review has been deleted successfully");

        verify(reviewRepository).delete(review);
        verify(courseRepository).save(course);

        assertThat(course.getReviewCount()).isEqualTo(0);
        assertThat(course.getAverageRating()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void deleteReviewByAdmin_shouldThrowAccessDenied_whenCurrentUserIsNotAdmin() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() ->
                reviewService.deleteReviewByAdmin(100L, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only admins can perform this action");

        verifyNoInteractions(reviewRepository);
        verifyNoInteractions(courseRepository);
    }

    @Test
    void deleteReviewByAdmin_shouldThrowResourceNotFound_whenReviewDoesNotExist() {
        // arrange
        Long adminId = 1L;
        Long reviewId = 100L;

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(adminId, Role.ADMIN);

        when(reviewRepository.findById(reviewId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                reviewService.deleteReviewByAdmin(reviewId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Review not found");

        verify(reviewRepository, never()).delete(any());
        verify(courseRepository, never()).save(any());
    }


}