package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.MessageResponse;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Lesson;
import com.global.lms.entity.Role;
import com.global.lms.entity.Section;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.LessonCompletionRepository;
import com.global.lms.repository.LessonRepository;
import com.global.lms.repository.UserRepository;
import com.global.lms.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import com.global.lms.exception.ResourceNotFoundException;
import static org.mockito.Mockito.doThrow;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonCompletionServiceTest {

    @Mock
    private LessonCompletionRepository lessonCompletionRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseProgressService courseProgressService;

    @Mock
    private CertificateService certificateService;

    @Mock
    private ProgressionService progressionService;

    @InjectMocks
    private LessonCompletionService lessonCompletionService;

    @Test
    void completeLesson_shouldCompleteLesson_whenStudentIsEnrolledAndCourseIsPublished() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonCompletionRepository.existsByStudentIdAndLessonId(studentId, lessonId))
                .thenReturn(false);

        // act
        MessageResponse response =
                lessonCompletionService.completeLesson(lessonId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Lesson completed successfully");

        verify(progressionService).validateSectionUnlockedForStudent(section, studentId);
        verify(lessonCompletionRepository).save(any());
        verify(courseProgressService).refreshProgress(student, course);
        verify(certificateService).issueCertificateIfCourseCompleted(student, course);
    }

    @Test
    void completeLesson_shouldCompleteLesson_whenStudentIsEnrolledAndCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonCompletionRepository.existsByStudentIdAndLessonId(studentId, lessonId))
                .thenReturn(false);

        // act
        MessageResponse response =
                lessonCompletionService.completeLesson(lessonId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Lesson completed successfully");

        verify(progressionService).validateSectionUnlockedForStudent(section, studentId);
        verify(lessonCompletionRepository).save(any());
        verify(courseProgressService).refreshProgress(student, course);
        verify(certificateService).issueCertificateIfCourseCompleted(student, course);
    }

    @Test
    void completeLesson_shouldNotSaveAgain_whenLessonAlreadyCompleted() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonCompletionRepository.existsByStudentIdAndLessonId(studentId, lessonId))
                .thenReturn(true);

        // act
        MessageResponse response =
                lessonCompletionService.completeLesson(lessonId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Lesson completed successfully");

        verify(progressionService).validateSectionUnlockedForStudent(section, studentId);
        verify(lessonCompletionRepository, never()).save(any());
        verifyNoInteractions(courseProgressService);
        verifyNoInteractions(certificateService);
    }

    @Test
    void completeLesson_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() ->
                lessonCompletionService.completeLesson(1000L, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can complete lessons");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(lessonRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(lessonCompletionRepository);
        verifyNoInteractions(courseProgressService);
        verifyNoInteractions(certificateService);
    }

    @Test
    void completeLesson_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                lessonCompletionService.completeLesson(lessonId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must enroll in the course to complete its lessons");

        verify(progressionService, never())
                .validateSectionUnlockedForStudent(any(), any());
        verify(lessonCompletionRepository, never()).save(any());
        verifyNoInteractions(courseProgressService);
        verifyNoInteractions(certificateService);
    }

    @Test
    void completeLesson_shouldThrowBadRequest_whenCourseIsDraft() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                lessonCompletionService.completeLesson(lessonId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This course is temporarily under review and will be available again soon.");

        verify(progressionService, never())
                .validateSectionUnlockedForStudent(any(), any());
        verify(lessonCompletionRepository, never()).save(any());
        verifyNoInteractions(courseProgressService);
        verifyNoInteractions(certificateService);
    }

    @Test
    void completeLesson_shouldSaveCompletionWithCorrectStudentAndLesson() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonCompletionRepository.existsByStudentIdAndLessonId(studentId, lessonId))
                .thenReturn(false);

        ArgumentCaptor<com.global.lms.entity.LessonCompletion> completionCaptor =
                ArgumentCaptor.forClass(com.global.lms.entity.LessonCompletion.class);

        // act
        lessonCompletionService.completeLesson(lessonId, currentUser);

        // assert
        verify(lessonCompletionRepository).save(completionCaptor.capture());

        com.global.lms.entity.LessonCompletion savedCompletion =
                completionCaptor.getValue();

        assertThat(savedCompletion.getStudent()).isEqualTo(student);
        assertThat(savedCompletion.getLesson()).isEqualTo(lesson);
        assertThat(savedCompletion.getCompletedAt()).isNotNull();
    }

    @Test
    void completeLesson_shouldThrowResourceNotFound_whenStudentDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long lessonId = 1000L;

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(studentId, Role.STUDENT);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                lessonCompletionService.completeLesson(lessonId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student not found");

        verifyNoInteractions(lessonRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(lessonCompletionRepository);
    }

    @Test
    void completeLesson_shouldThrowResourceNotFound_whenLessonDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                lessonCompletionService.completeLesson(lessonId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Lesson not found");

        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(lessonCompletionRepository);
    }

    @Test
    void completeLesson_shouldNotSaveCompletion_whenSectionIsLocked() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        doThrow(new BadRequestException("Previous section quiz must be passed first"))
                .when(progressionService)
                .validateSectionUnlockedForStudent(section, studentId);

        // act + assert
        assertThatThrownBy(() ->
                lessonCompletionService.completeLesson(lessonId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Previous section quiz must be passed first");

        verify(lessonCompletionRepository, never()).save(any());
        verifyNoInteractions(courseProgressService);
        verifyNoInteractions(certificateService);
    }


}