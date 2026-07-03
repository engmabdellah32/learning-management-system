package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.CourseProgressResponse;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseProgress;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.repository.CourseProgressRepository;
import com.global.lms.repository.CourseRepository;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.LessonCompletionRepository;
import com.global.lms.repository.LessonRepository;
import com.global.lms.repository.QuizRepository;
import com.global.lms.repository.QuizSubmissionRepository;
import com.global.lms.repository.UserRepository;
import com.global.lms.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseProgressServiceTest {

    @Mock
    private CourseProgressRepository courseProgressRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private LessonCompletionRepository lessonCompletionRepository;

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private QuizSubmissionRepository quizSubmissionRepository;

    @InjectMocks
    private CourseProgressService courseProgressService;

    @Test
    void createInitialProgress_shouldReturnExistingProgress_whenProgressAlreadyExists() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CourseProgress existingProgress =
                TestDataFactory.courseProgress(student, course);

        when(courseProgressRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(existingProgress));

        // act
        CourseProgress result =
                courseProgressService.createInitialProgress(student, course);

        // assert
        assertThat(result).isEqualTo(existingProgress);

        verify(courseProgressRepository, never()).save(any());
        verifyNoInteractions(lessonRepository);
    }

    @Test
    void createInitialProgress_shouldCreateProgress_whenProgressDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(courseProgressRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(5L);

        when(courseProgressRepository.save(any(CourseProgress.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ArgumentCaptor<CourseProgress> progressCaptor =
                ArgumentCaptor.forClass(CourseProgress.class);

        // act
        CourseProgress result =
                courseProgressService.createInitialProgress(student, course);

        // assert
        verify(courseProgressRepository).save(progressCaptor.capture());

        CourseProgress savedProgress = progressCaptor.getValue();

        assertThat(result).isEqualTo(savedProgress);
        assertThat(savedProgress.getStudent()).isEqualTo(student);
        assertThat(savedProgress.getCourse()).isEqualTo(course);
        assertThat(savedProgress.getCompletedLessonsCount()).isZero();
        assertThat(savedProgress.getTotalLessonsCount()).isEqualTo(5);
        assertThat(savedProgress.getProgressPercentage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(savedProgress.isCompleted()).isFalse();
        assertThat(savedProgress.getUpdatedAt()).isNotNull();
    }

    @Test
    void createInitialProgress_shouldThrowResourceNotFound_whenExistsTrueButProgressNotFound() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(courseProgressRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                courseProgressService.createInitialProgress(student, course)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Course progress not found");

        verify(courseProgressRepository, never()).save(any());
    }

    @Test
    void refreshProgress_shouldUpdateExistingProgress_whenSomeLessonsCompleted() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CourseProgress existingProgress =
                TestDataFactory.courseProgress(student, course);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(existingProgress));

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(4L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(2L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(2L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(1L);

        when(courseProgressRepository.save(existingProgress))
                .thenReturn(existingProgress);

        // act
        CourseProgress result =
                courseProgressService.refreshProgress(student, course);

        // assert
        assertThat(result).isEqualTo(existingProgress);
        assertThat(result.getTotalLessonsCount()).isEqualTo(4);
        assertThat(result.getCompletedLessonsCount()).isEqualTo(2);
        assertThat(result.getProgressPercentage()).isEqualByComparingTo("50.00");
        assertThat(result.isCompleted()).isFalse();
        assertThat(result.getUpdatedAt()).isNotNull();

        verify(courseProgressRepository).save(existingProgress);
    }

    @Test
    void refreshProgress_shouldMarkCourseCompleted_whenAllLessonsCompletedAndAllQuizzesPassed() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CourseProgress existingProgress =
                TestDataFactory.courseProgress(student, course);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(existingProgress));

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(5L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(5L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(2L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(2L);

        when(courseProgressRepository.save(existingProgress))
                .thenReturn(existingProgress);

        // act
        CourseProgress result =
                courseProgressService.refreshProgress(student, course);

        // assert
        assertThat(result.getTotalLessonsCount()).isEqualTo(5);
        assertThat(result.getCompletedLessonsCount()).isEqualTo(5);
        assertThat(result.getProgressPercentage()).isEqualByComparingTo("100.00");
        assertThat(result.isCompleted()).isTrue();
    }

    @Test
    void refreshProgress_shouldNotMarkCourseCompleted_whenCourseHasNoLessons() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CourseProgress existingProgress =
                TestDataFactory.courseProgress(student, course);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(existingProgress));

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(0L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(0L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(0L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(0L);

        when(courseProgressRepository.save(existingProgress))
                .thenReturn(existingProgress);

        // act
        CourseProgress result =
                courseProgressService.refreshProgress(student, course);

        // assert
        assertThat(result.getTotalLessonsCount()).isZero();
        assertThat(result.getCompletedLessonsCount()).isZero();
        assertThat(result.getProgressPercentage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.isCompleted()).isFalse();
    }

    @Test
    void refreshProgress_shouldCapProgressPercentageAt100() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CourseProgress existingProgress =
                TestDataFactory.courseProgress(student, course);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(existingProgress));

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(5L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(7L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(0L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(0L);

        when(courseProgressRepository.save(existingProgress))
                .thenReturn(existingProgress);

        // act
        CourseProgress result =
                courseProgressService.refreshProgress(student, course);

        // assert
        assertThat(result.getCompletedLessonsCount()).isEqualTo(7);
        assertThat(result.getProgressPercentage()).isEqualByComparingTo("100.00");
        assertThat(result.isCompleted()).isTrue();
    }

    @Test
    void refreshProgress_shouldCreateInitialProgress_whenProgressDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.empty());

        when(courseProgressRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(4L);

        when(courseProgressRepository.save(any(CourseProgress.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(1L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(1L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(0L);

        // act
        CourseProgress result =
                courseProgressService.refreshProgress(student, course);

        // assert
        assertThat(result.getTotalLessonsCount()).isEqualTo(4);
        assertThat(result.getCompletedLessonsCount()).isEqualTo(1);
        assertThat(result.getProgressPercentage()).isEqualByComparingTo("25.00");
        assertThat(result.isCompleted()).isFalse();

        verify(courseProgressRepository, times(2)).save(any(CourseProgress.class));
    }

    @Test
    void getCourseProgress_shouldReturnProgress_whenCourseIsPublishedAndStudentIsEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CourseProgress progress = TestDataFactory.courseProgress(student, course);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(progress));

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(4L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(2L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(2L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(1L);

        when(courseProgressRepository.save(progress))
                .thenReturn(progress);

        // act
        CourseProgressResponse result =
                courseProgressService.getCourseProgress(courseId, currentUser);

        // assert
        assertThat(result.getCourseId()).isEqualTo(courseId);
        assertThat(result.getStudentId()).isEqualTo(studentId);
        assertThat(result.getTotalLessonsCount()).isEqualTo(4);
        assertThat(result.getCompletedLessonsCount()).isEqualTo(2);
        assertThat(result.getProgressPercentage()).isEqualByComparingTo("50.00");
        assertThat(result.isCompleted()).isFalse();
    }

    @Test
    void getCourseProgress_shouldReturnProgress_whenCourseIsArchivedAndStudentIsEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);

        CourseProgress progress = TestDataFactory.courseProgress(student, course);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(courseProgressRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(progress));

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(3L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(3L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(1L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(1L);

        when(courseProgressRepository.save(progress))
                .thenReturn(progress);

        // act
        CourseProgressResponse result =
                courseProgressService.getCourseProgress(courseId, currentUser);

        // assert
        assertThat(result.getCourseId()).isEqualTo(courseId);
        assertThat(result.getStudentId()).isEqualTo(studentId);
        assertThat(result.getProgressPercentage()).isEqualByComparingTo("100.00");
        assertThat(result.isCompleted()).isTrue();

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
    }

    @Test
    void getCourseProgress_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() ->
                courseProgressService.getCourseProgress(10L, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can view course progress");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(courseRepository);
    }

    @Test
    void getCourseProgress_shouldThrowResourceNotFound_whenStudentDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long courseId = 10L;

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(studentId, Role.STUDENT);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                courseProgressService.getCourseProgress(courseId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student not found");

        verifyNoInteractions(courseRepository);
    }

    @Test
    void getCourseProgress_shouldThrowResourceNotFound_whenCourseDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                courseProgressService.getCourseProgress(courseId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Course not found");

        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void getCourseProgress_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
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

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                courseProgressService.getCourseProgress(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must enroll in the course to view your progress");

        verifyNoInteractions(courseProgressRepository);
    }

    @Test
    void getCourseProgress_shouldThrowBadRequest_whenCourseIsDraft() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                courseProgressService.getCourseProgress(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This course is temporarily under review and progress is not available right now.");

        verifyNoInteractions(courseProgressRepository);
    }
}