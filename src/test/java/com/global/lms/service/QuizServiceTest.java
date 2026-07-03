package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.CreateQuizRequest;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.QuizResponse;
import com.global.lms.dto.UpdateQuizRequest;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Quiz;
import com.global.lms.entity.Role;
import com.global.lms.entity.Section;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.DuplicateResourceException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.QuizMapper;
import com.global.lms.repository.QuizRepository;
import com.global.lms.repository.QuizSubmissionRepository;
import com.global.lms.repository.SectionRepository;
import com.global.lms.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private SectionRepository sectionRepository;

    @Mock
    private QuizSubmissionRepository quizSubmissionRepository;

    @Mock
    private QuizMapper quizMapper;

    @Mock
    private CourseWorkflowService courseWorkflowService;

    @InjectMocks
    private QuizService quizService;

    @Test
    void createQuiz_shouldCreateQuiz_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CreateQuizRequest request = new CreateQuizRequest();
        request.setTitle("  Final Quiz  ");
        request.setDescription("  Section quiz  ");
        request.setPassingScore(70);
        request.setMaxAttempts(2);

        QuizResponse response = quizResponse(quizId, sectionId, courseId, "Final Quiz", "Section quiz", 70, 2);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(quizRepository.existsBySectionId(sectionId))
                .thenReturn(false);

        when(quizRepository.save(any(Quiz.class)))
                .thenAnswer(invocation -> {
                    Quiz quiz = invocation.getArgument(0);
                    quiz.setId(quizId);
                    return quiz;
                });

        when(quizMapper.toResponse(any(Quiz.class)))
                .thenReturn(response);

        ArgumentCaptor<Quiz> quizCaptor =
                ArgumentCaptor.forClass(Quiz.class);

        // act
        QuizResponse result =
                quizService.createQuiz(sectionId, request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(quizId);
        assertThat(result.getTitle()).isEqualTo("Final Quiz");
        assertThat(result.getDescription()).isEqualTo("Section quiz");
        assertThat(result.getPassingScore()).isEqualTo(70);
        assertThat(result.getMaxAttempts()).isEqualTo(2);

        verify(quizRepository).save(quizCaptor.capture());

        Quiz savedQuiz = quizCaptor.getValue();

        assertThat(savedQuiz.getSection()).isEqualTo(section);
        assertThat(savedQuiz.getTitle()).isEqualTo("Final Quiz");
        assertThat(savedQuiz.getDescription()).isEqualTo("Section quiz");
        assertThat(savedQuiz.getPassingScore()).isEqualTo(70);
        assertThat(savedQuiz.getMaxAttempts()).isEqualTo(2);
        assertThat(savedQuiz.getCreatedAt()).isNotNull();
        assertThat(savedQuiz.getUpdatedAt()).isNotNull();

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
    }

    @Test
    void createQuiz_shouldSetDescriptionToNull_whenDescriptionIsBlank() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CreateQuizRequest request = new CreateQuizRequest();
        request.setTitle("Quiz");
        request.setDescription("     ");
        request.setPassingScore(60);
        request.setMaxAttempts(3);

        QuizResponse response = quizResponse(1000L, sectionId, courseId, "Quiz", null, 60, 3);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(quizRepository.existsBySectionId(sectionId))
                .thenReturn(false);

        when(quizRepository.save(any(Quiz.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(quizMapper.toResponse(any(Quiz.class)))
                .thenReturn(response);

        ArgumentCaptor<Quiz> quizCaptor =
                ArgumentCaptor.forClass(Quiz.class);

        // act
        quizService.createQuiz(sectionId, request, currentUser);

        // assert
        verify(quizRepository).save(quizCaptor.capture());

        Quiz savedQuiz = quizCaptor.getValue();

        assertThat(savedQuiz.getDescription()).isNull();
    }

    @Test
    void createQuiz_shouldThrowResourceNotFound_whenSectionDoesNotExist() {
        // arrange
        Long sectionId = 100L;

        CreateQuizRequest request = new CreateQuizRequest();
        request.setTitle("Quiz");
        request.setPassingScore(60);
        request.setMaxAttempts(3);

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizService.createQuiz(sectionId, request, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Section not found");

        verifyNoInteractions(quizRepository);
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void createQuiz_shouldThrowAccessDenied_whenCurrentUserIsNotInstructor() {
        // arrange
        Long sectionId = 100L;
        Long instructorId = 2L;

        User student = TestDataFactory.user(1L, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CreateQuizRequest request = new CreateQuizRequest();
        request.setTitle("Quiz");
        request.setPassingScore(60);
        request.setMaxAttempts(3);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        // act + assert
        assertThatThrownBy(() ->
                quizService.createQuiz(sectionId, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only instructors can perform this action");

        verifyNoInteractions(quizRepository);
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void createQuiz_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
        // arrange
        Long ownerInstructorId = 2L;
        Long otherInstructorId = 3L;
        Long sectionId = 100L;

        User owner = TestDataFactory.user(ownerInstructorId, Role.INSTRUCTOR);
        User otherInstructor = TestDataFactory.user(otherInstructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, owner);
        Section section = TestDataFactory.section(sectionId, course);

        CreateQuizRequest request = new CreateQuizRequest();
        request.setTitle("Quiz");
        request.setPassingScore(60);
        request.setMaxAttempts(3);

        CustomUserDetails currentUser = new CustomUserDetails(otherInstructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        // act + assert
        assertThatThrownBy(() ->
                quizService.createQuiz(sectionId, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to manage this course quiz");

        verifyNoInteractions(quizRepository);
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void createQuiz_shouldThrowDuplicateResource_whenSectionAlreadyHasQuiz() {
        // arrange
        Long instructorId = 2L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CreateQuizRequest request = new CreateQuizRequest();
        request.setTitle("Quiz");
        request.setPassingScore(60);
        request.setMaxAttempts(3);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(quizRepository.existsBySectionId(sectionId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                quizService.createQuiz(sectionId, request, currentUser)
        )
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("This section already has a quiz");

        verify(quizRepository, never()).save(any());
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void getQuizForManagementBySectionId_shouldReturnQuiz_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        QuizResponse response = quizResponse(quizId, sectionId, courseId, "Quiz 1000", "Quiz description", 60, 3);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(quizMapper.toResponse(quiz))
                .thenReturn(response);

        // act
        QuizResponse result =
                quizService.getQuizForManagementBySectionId(sectionId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(quizId);
        assertThat(result.getSectionId()).isEqualTo(sectionId);
        assertThat(result.getCourseId()).isEqualTo(courseId);
    }

    @Test
    void getQuizForManagementBySectionId_shouldAllowAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        QuizResponse response = quizResponse(quizId, sectionId, courseId, "Quiz 1000", "Quiz description", 60, 3);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(quizMapper.toResponse(quiz))
                .thenReturn(response);

        // act
        QuizResponse result =
                quizService.getQuizForManagementBySectionId(sectionId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(quizId);
        assertThat(result.getSectionId()).isEqualTo(sectionId);
    }

    @Test
    void getQuizForManagementBySectionId_shouldThrowResourceNotFound_whenQuizDoesNotExist() {
        // arrange
        Long instructorId = 2L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizService.getQuizForManagementBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found for this section");

        verify(quizMapper, never()).toResponse(any());
    }

    @Test
    void getQuizForManagementBySectionId_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
        // arrange
        Long ownerId = 2L;
        Long otherInstructorId = 3L;
        Long sectionId = 100L;

        User owner = TestDataFactory.user(ownerId, Role.INSTRUCTOR);
        User otherInstructor = TestDataFactory.user(otherInstructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, owner);
        Section section = TestDataFactory.section(sectionId, course);

        CustomUserDetails currentUser = new CustomUserDetails(otherInstructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        // act + assert
        assertThatThrownBy(() ->
                quizService.getQuizForManagementBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view this quiz");

        verifyNoInteractions(quizRepository);
    }

    @Test
    void getQuizForManagement_shouldReturnQuiz_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        QuizResponse response = quizResponse(quizId, sectionId, courseId, "Quiz 1000", "Quiz description", 60, 3);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizMapper.toResponse(quiz))
                .thenReturn(response);

        // act
        QuizResponse result =
                quizService.getQuizForManagement(quizId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(quizId);
        assertThat(result.getSectionId()).isEqualTo(sectionId);
    }

    @Test
    void getQuizForManagement_shouldAllowAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        QuizResponse response = quizResponse(quizId, sectionId, courseId, "Quiz 1000", "Quiz description", 60, 3);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizMapper.toResponse(quiz))
                .thenReturn(response);

        // act
        QuizResponse result =
                quizService.getQuizForManagement(quizId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(quizId);
    }

    @Test
    void getQuizForManagement_shouldThrowResourceNotFound_whenQuizDoesNotExist() {
        // arrange
        Long quizId = 1000L;

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.ADMIN);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizService.getQuizForManagement(quizId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found");

        verify(quizMapper, never()).toResponse(any());
    }

    @Test
    void getQuizForManagement_shouldThrowAccessDenied_whenStudentTriesToViewManagementQuiz() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long quizId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                quizService.getQuizForManagement(quizId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view this quiz");

        verify(quizMapper, never()).toResponse(any());
    }

    @Test
    void updateQuiz_shouldUpdateQuiz_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        Quiz quiz = TestDataFactory.quiz(quizId, section);
        quiz.setTitle("Old title");
        quiz.setDescription("Old description");
        quiz.setPassingScore(60);
        quiz.setMaxAttempts(3);

        UpdateQuizRequest request = new UpdateQuizRequest();
        request.setTitle("  New title  ");
        request.setDescription("  New description  ");
        request.setPassingScore(80);
        request.setMaxAttempts(5);

        QuizResponse response = quizResponse(quizId, sectionId, courseId, "New title", "New description", 80, 5);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizRepository.save(quiz))
                .thenReturn(quiz);

        when(quizMapper.toResponse(quiz))
                .thenReturn(response);

        // act
        QuizResponse result =
                quizService.updateQuiz(quizId, request, currentUser);

        // assert
        assertThat(result.getTitle()).isEqualTo("New title");
        assertThat(result.getDescription()).isEqualTo("New description");
        assertThat(result.getPassingScore()).isEqualTo(80);
        assertThat(result.getMaxAttempts()).isEqualTo(5);

        assertThat(quiz.getTitle()).isEqualTo("New title");
        assertThat(quiz.getDescription()).isEqualTo("New description");
        assertThat(quiz.getPassingScore()).isEqualTo(80);
        assertThat(quiz.getMaxAttempts()).isEqualTo(5);
        assertThat(quiz.getUpdatedAt()).isNotNull();

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
        verify(quizRepository).save(quiz);
    }

    @Test
    void updateQuiz_shouldSetDescriptionToNull_whenDescriptionIsBlank() {
        // arrange
        Long instructorId = 2L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);
        quiz.setDescription("Old description");

        UpdateQuizRequest request = new UpdateQuizRequest();
        request.setDescription("   ");

        QuizResponse response = quizResponse(quizId, section.getId(), course.getId(), quiz.getTitle(), null, quiz.getPassingScore(), quiz.getMaxAttempts());

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizRepository.save(quiz))
                .thenReturn(quiz);

        when(quizMapper.toResponse(quiz))
                .thenReturn(response);

        // act
        quizService.updateQuiz(quizId, request, currentUser);

        // assert
        assertThat(quiz.getDescription()).isNull();

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
        verify(quizRepository).save(quiz);
    }

    @Test
    void updateQuiz_shouldThrowResourceNotFound_whenQuizDoesNotExist() {
        // arrange
        Long quizId = 1000L;

        UpdateQuizRequest request = new UpdateQuizRequest();
        request.setTitle("New title");

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizService.updateQuiz(quizId, request, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found");

        verify(quizRepository, never()).save(any());
    }

    @Test
    void updateQuiz_shouldThrowAccessDenied_whenCurrentUserIsNotInstructor() {
        // arrange
        Long quizId = 1000L;

        User student = TestDataFactory.user(1L, Role.STUDENT);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        UpdateQuizRequest request = new UpdateQuizRequest();
        request.setTitle("New title");

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                quizService.updateQuiz(quizId, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only instructors can perform this action");

        verify(quizRepository, never()).save(any());
    }

    @Test
    void updateQuiz_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
        // arrange
        Long ownerId = 2L;
        Long otherInstructorId = 3L;
        Long quizId = 1000L;

        User owner = TestDataFactory.user(ownerId, Role.INSTRUCTOR);
        User otherInstructor = TestDataFactory.user(otherInstructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, owner);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        UpdateQuizRequest request = new UpdateQuizRequest();
        request.setTitle("New title");

        CustomUserDetails currentUser = new CustomUserDetails(otherInstructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                quizService.updateQuiz(quizId, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to manage this course quiz");

        verify(quizRepository, never()).save(any());
    }

    @Test
    void updateQuiz_shouldThrowBadRequest_whenTitleIsBlank() {
        // arrange
        Long instructorId = 2L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        UpdateQuizRequest request = new UpdateQuizRequest();
        request.setTitle("   ");

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                quizService.updateQuiz(quizId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Quiz title cannot be blank");

        verify(quizRepository, never()).save(any());
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void updateQuiz_shouldSaveEvenWhenNoFieldsProvided() {
        // arrange
        Long instructorId = 2L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        UpdateQuizRequest request = new UpdateQuizRequest();

        QuizResponse response = quizResponse(
                quizId,
                section.getId(),
                course.getId(),
                quiz.getTitle(),
                quiz.getDescription(),
                quiz.getPassingScore(),
                quiz.getMaxAttempts()
        );

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizRepository.save(quiz))
                .thenReturn(quiz);

        when(quizMapper.toResponse(quiz))
                .thenReturn(response);

        // act
        QuizResponse result =
                quizService.updateQuiz(quizId, request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(quizId);
        assertThat(quiz.getUpdatedAt()).isNotNull();

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
        verify(quizRepository).save(quiz);
    }

    @Test
    void deleteQuiz_shouldDeleteQuiz_whenInstructorOwnsCourseAndQuizHasNoSubmissions() {
        // arrange
        Long instructorId = 2L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizSubmissionRepository.existsByQuizId(quizId))
                .thenReturn(false);

        // act
        MessageResponse response =
                quizService.deleteQuiz(quizId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Quiz deleted successfully");

        verify(quizRepository).delete(quiz);
        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
    }

    @Test
    void deleteQuiz_shouldThrowResourceNotFound_whenQuizDoesNotExist() {
        // arrange
        Long quizId = 1000L;

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizService.deleteQuiz(quizId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found");

        verify(quizRepository, never()).delete(any(Quiz.class));
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void deleteQuiz_shouldThrowAccessDenied_whenCurrentUserIsNotInstructor() {
        // arrange
        Long quizId = 1000L;

        User student = TestDataFactory.user(1L, Role.STUDENT);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                quizService.deleteQuiz(quizId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only instructors can perform this action");

        verify(quizRepository, never()).delete(any(Quiz.class));
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void deleteQuiz_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
        // arrange
        Long ownerId = 2L;
        Long otherInstructorId = 3L;
        Long quizId = 1000L;

        User owner = TestDataFactory.user(ownerId, Role.INSTRUCTOR);
        User otherInstructor = TestDataFactory.user(otherInstructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, owner);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(otherInstructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                quizService.deleteQuiz(quizId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to manage this course quiz");

        verify(quizRepository, never()).delete(any(Quiz.class));
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void deleteQuiz_shouldThrowBadRequest_whenQuizHasSubmissions() {
        // arrange
        Long instructorId = 2L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizSubmissionRepository.existsByQuizId(quizId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                quizService.deleteQuiz(quizId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Quiz cannot be deleted because it has submissions");

        verify(quizRepository, never()).delete(any(Quiz.class));
        verifyNoInteractions(courseWorkflowService);
    }

    private QuizResponse quizResponse(Long id,
                                      Long sectionId,
                                      Long courseId,
                                      String title,
                                      String description,
                                      int passingScore,
                                      int maxAttempts) {
        QuizResponse response = new QuizResponse();
        response.setId(id);
        response.setSectionId(sectionId);
        response.setCourseId(courseId);
        response.setTitle(title);
        response.setDescription(description);
        response.setPassingScore(passingScore);
        response.setMaxAttempts(maxAttempts);
        return response;
    }
}