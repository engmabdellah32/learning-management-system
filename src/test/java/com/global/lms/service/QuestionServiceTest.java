package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.ChoiceRequest;
import com.global.lms.dto.QuestionResponse;
import com.global.lms.dto.QuizResponse;
import com.global.lms.dto.QuizWithQuestionsResponse;
import com.global.lms.dto.CreateQuestionRequest;
import com.global.lms.entity.Choice;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Question;
import com.global.lms.entity.Quiz;
import com.global.lms.entity.Role;
import com.global.lms.entity.Section;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.QuizMapper;
import com.global.lms.repository.ChoiceRepository;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.LessonCompletionRepository;
import com.global.lms.repository.LessonRepository;
import com.global.lms.repository.QuestionRepository;
import com.global.lms.repository.QuizRepository;
import com.global.lms.repository.QuizSubmissionRepository;
import com.global.lms.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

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
class QuestionServiceTest {

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ChoiceRepository choiceRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private LessonCompletionRepository lessonCompletionRepository;

    @Mock
    private QuizSubmissionRepository quizSubmissionRepository;

    @Mock
    private QuizMapper quizMapper;

    @InjectMocks
    private QuestionService questionService;

    @Test
    void addQuestion_shouldAddQuestionWithChoices_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long questionId = 2000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CreateQuestionRequest request = new CreateQuestionRequest();
        request.setContent("  What is Spring Boot?  ");
        request.setOrderIndex(1);
        request.setChoices(List.of(
                choiceRequest("  Framework  ", true),
                choiceRequest("Library", false)
        ));

        Question savedQuestion = TestDataFactory.question(questionId, quiz, 1);
        savedQuestion.setContent("What is Spring Boot?");

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.existsByQuizIdAndOrderIndex(quizId, 1))
                .thenReturn(false);

        when(questionRepository.save(any(Question.class)))
                .thenReturn(savedQuestion);

        when(choiceRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ArgumentCaptor<Question> questionCaptor =
                ArgumentCaptor.forClass(Question.class);

        ArgumentCaptor<List<Choice>> choicesCaptor =
                ArgumentCaptor.forClass(List.class);

        // act
        QuestionResponse result =
                questionService.addQuestion(quizId, request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(questionId);
        assertThat(result.getContent()).isEqualTo("What is Spring Boot?");
        assertThat(result.getOrderIndex()).isEqualTo(1);
        assertThat(result.getChoices()).hasSize(2);
        assertThat(result.getChoices().get(0).getText()).isEqualTo("Framework");
        assertThat(result.getChoices().get(0).getIsCorrect()).isTrue();
        assertThat(result.getChoices().get(1).getText()).isEqualTo("Library");
        assertThat(result.getChoices().get(1).getIsCorrect()).isFalse();

        verify(questionRepository).save(questionCaptor.capture());
        Question questionToSave = questionCaptor.getValue();

        assertThat(questionToSave.getQuiz()).isEqualTo(quiz);
        assertThat(questionToSave.getContent()).isEqualTo("What is Spring Boot?");
        assertThat(questionToSave.getOrderIndex()).isEqualTo(1);

        verify(choiceRepository).saveAll(choicesCaptor.capture());
        List<Choice> choicesToSave = choicesCaptor.getValue();

        assertThat(choicesToSave).hasSize(2);
        assertThat(choicesToSave.get(0).getQuestion()).isEqualTo(savedQuestion);
        assertThat(choicesToSave.get(0).getText()).isEqualTo("Framework");
        assertThat(choicesToSave.get(0).isCorrect()).isTrue();
        assertThat(choicesToSave.get(1).getText()).isEqualTo("Library");
        assertThat(choicesToSave.get(1).isCorrect()).isFalse();
    }

    @Test
    void addQuestion_shouldThrowResourceNotFound_whenQuizDoesNotExist() {
        // arrange
        Long quizId = 1000L;

        CreateQuestionRequest request = validCreateQuestionRequest();

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                questionService.addQuestion(quizId, request, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found");

        verifyNoInteractions(questionRepository);
        verifyNoInteractions(choiceRepository);
    }

    @Test
    void addQuestion_shouldThrowAccessDenied_whenCurrentUserIsNotInstructor() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long quizId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CreateQuestionRequest request = validCreateQuestionRequest();

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                questionService.addQuestion(quizId, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only instructors can perform this action");

        verifyNoInteractions(questionRepository);
        verifyNoInteractions(choiceRepository);
    }

    @Test
    void addQuestion_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
        // arrange
        Long ownerId = 2L;
        Long otherInstructorId = 3L;
        Long quizId = 1000L;

        User owner = TestDataFactory.user(ownerId, Role.INSTRUCTOR);
        User otherInstructor = TestDataFactory.user(otherInstructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, owner);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CreateQuestionRequest request = validCreateQuestionRequest();

        CustomUserDetails currentUser = new CustomUserDetails(otherInstructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                questionService.addQuestion(quizId, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to manage this quiz");

        verifyNoInteractions(questionRepository);
        verifyNoInteractions(choiceRepository);
    }

    @Test
    void addQuestion_shouldThrowBadRequest_whenOrderIndexAlreadyExists() {
        // arrange
        Long instructorId = 2L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CreateQuestionRequest request = validCreateQuestionRequest();
        request.setOrderIndex(1);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.existsByQuizIdAndOrderIndex(quizId, 1))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                questionService.addQuestion(quizId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Order index already exists in this quiz");

        verify(questionRepository, never()).save(any());
        verifyNoInteractions(choiceRepository);
    }

    @Test
    void addQuestion_shouldThrowBadRequest_whenNoCorrectChoiceExists() {
        // arrange
        Long instructorId = 2L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CreateQuestionRequest request = new CreateQuestionRequest();
        request.setContent("Question");
        request.setOrderIndex(1);
        request.setChoices(List.of(
                choiceRequest("A", false),
                choiceRequest("B", false)
        ));

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.existsByQuizIdAndOrderIndex(quizId, 1))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                questionService.addQuestion(quizId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Exactly one correct answer is required");

        verify(questionRepository, never()).save(any());
        verifyNoInteractions(choiceRepository);
    }

    @Test
    void addQuestion_shouldThrowBadRequest_whenMoreThanOneCorrectChoiceExists() {
        // arrange
        Long instructorId = 2L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CreateQuestionRequest request = new CreateQuestionRequest();
        request.setContent("Question");
        request.setOrderIndex(1);
        request.setChoices(List.of(
                choiceRequest("A", true),
                choiceRequest("B", true)
        ));

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.existsByQuizIdAndOrderIndex(quizId, 1))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                questionService.addQuestion(quizId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Exactly one correct answer is required");

        verify(questionRepository, never()).save(any());
        verifyNoInteractions(choiceRepository);
    }

    @Test
    void getQuizWithQuestionsForManagement_shouldReturnQuestionsWithCorrectAnswers_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long questionId = 2000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        Question question = TestDataFactory.question(questionId, quiz, 1);
        Choice correctChoice = TestDataFactory.choice(3000L, question, true);
        Choice wrongChoice = TestDataFactory.choice(3001L, question, false);

        QuizResponse quizResponse = quizResponse(quizId, sectionId, courseId);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(question));

        when(choiceRepository.findByQuestionId(questionId))
                .thenReturn(List.of(correctChoice, wrongChoice));

        when(quizMapper.toResponse(quiz))
                .thenReturn(quizResponse);

        // act
        QuizWithQuestionsResponse result =
                questionService.getQuizWithQuestionsForManagement(quizId, currentUser);

        // assert
        assertThat(result.getQuiz()).isEqualTo(quizResponse);
        assertThat(result.getQuestions()).hasSize(1);
        assertThat(result.getQuestions().get(0).getId()).isEqualTo(questionId);
        assertThat(result.getQuestions().get(0).getChoices()).hasSize(2);
        assertThat(result.getQuestions().get(0).getChoices().get(0).getIsCorrect()).isTrue();
        assertThat(result.getQuestions().get(0).getChoices().get(1).getIsCorrect()).isFalse();
    }

    @Test
    void getQuizWithQuestionsForManagement_shouldReturnQuestionsWithCorrectAnswers_whenAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long quizId = 1000L;
        Long questionId = 2000L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(100L, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        Question question = TestDataFactory.question(questionId, quiz, 1);
        Choice correctChoice = TestDataFactory.choice(3000L, question, true);

        QuizResponse quizResponse = quizResponse(quizId, section.getId(), course.getId());

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(question));

        when(choiceRepository.findByQuestionId(questionId))
                .thenReturn(List.of(correctChoice));

        when(quizMapper.toResponse(quiz))
                .thenReturn(quizResponse);

        // act
        QuizWithQuestionsResponse result =
                questionService.getQuizWithQuestionsForManagement(quizId, currentUser);

        // assert
        assertThat(result.getQuestions()).hasSize(1);
        assertThat(result.getQuestions().get(0).getChoices().get(0).getIsCorrect()).isTrue();
    }

    @Test
    void getQuizWithQuestionsForManagement_shouldThrowResourceNotFound_whenQuizDoesNotExist() {
        // arrange
        Long quizId = 1000L;

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.ADMIN);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                questionService.getQuizWithQuestionsForManagement(quizId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found");

        verifyNoInteractions(questionRepository);
        verifyNoInteractions(choiceRepository);
    }

    @Test
    void getQuizWithQuestionsForManagement_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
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
                questionService.getQuizWithQuestionsForManagement(quizId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view this quiz");

        verifyNoInteractions(questionRepository);
        verifyNoInteractions(choiceRepository);
    }

    @Test
    void getQuizForStudentBySectionId_shouldReturnQuizWithoutCorrectAnswers_whenStudentHasAccess() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long questionId = 2000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        Question question = TestDataFactory.question(questionId, quiz, 1);
        Choice correctChoice = TestDataFactory.choice(3000L, question, true);
        Choice wrongChoice = TestDataFactory.choice(3001L, question, false);

        QuizResponse quizResponse = quizResponse(quizId, sectionId, courseId);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(2L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(2L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(question));

        when(choiceRepository.findByQuestionId(questionId))
                .thenReturn(List.of(correctChoice, wrongChoice));

        when(quizMapper.toResponse(quiz))
                .thenReturn(quizResponse);

        // act
        QuizWithQuestionsResponse result =
                questionService.getQuizForStudentBySectionId(sectionId, currentUser);

        // assert
        assertThat(result.getQuiz()).isEqualTo(quizResponse);
        assertThat(result.getQuestions()).hasSize(1);
        assertThat(result.getQuestions().get(0).getChoices()).hasSize(2);

        assertThat(result.getQuestions().get(0).getChoices().get(0).getIsCorrect()).isNull();
        assertThat(result.getQuestions().get(0).getChoices().get(1).getIsCorrect()).isNull();
    }

    @Test
    void getQuizForStudentBySectionId_shouldAllowEnrolledStudent_whenCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long questionId = 2000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);
        Question question = TestDataFactory.question(questionId, quiz, 1);
        Choice choice = TestDataFactory.choice(3000L, question, true);

        QuizResponse quizResponse = quizResponse(quizId, sectionId, courseId);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(1L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(1L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(question));

        when(choiceRepository.findByQuestionId(questionId))
                .thenReturn(List.of(choice));

        when(quizMapper.toResponse(quiz))
                .thenReturn(quizResponse);

        // act
        QuizWithQuestionsResponse result =
                questionService.getQuizForStudentBySectionId(sectionId, currentUser);

        // assert
        assertThat(result.getQuiz().getId()).isEqualTo(quizId);
        assertThat(result.getQuestions()).hasSize(1);
        assertThat(result.getQuestions().get(0).getChoices().get(0).getIsCorrect()).isNull();
    }

    @Test
    void getQuizForStudentBySectionId_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() ->
                questionService.getQuizForStudentBySectionId(100L, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can access this quiz endpoint");

        verifyNoInteractions(quizRepository);
    }

    @Test
    void getQuizForStudentBySectionId_shouldThrowResourceNotFound_whenQuizDoesNotExistForSection() {
        // arrange
        Long sectionId = 100L;

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.STUDENT);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                questionService.getQuizForStudentBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found for this section");

        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void getQuizForStudentBySectionId_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                questionService.getQuizForStudentBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must enroll in the course to access this quiz");

        verifyNoInteractions(lessonRepository);
        verifyNoInteractions(questionRepository);
    }

    @Test
    void getQuizForStudentBySectionId_shouldThrowBadRequest_whenCourseIsDraft() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                questionService.getQuizForStudentBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This course is temporarily under review and quizzes are not available right now.");

        verifyNoInteractions(lessonRepository);
        verifyNoInteractions(questionRepository);
    }

    @Test
    void getQuizForStudentBySectionId_shouldThrowBadRequest_whenSectionHasNoLessons() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(0L);

        // act + assert
        assertThatThrownBy(() ->
                questionService.getQuizForStudentBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This section has no lessons to complete before the quiz");

        verifyNoInteractions(questionRepository);
    }

    @Test
    void getQuizForStudentBySectionId_shouldThrowBadRequest_whenStudentDidNotCompleteAllLessons() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(3L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(2L);

        // act + assert
        assertThatThrownBy(() ->
                questionService.getQuizForStudentBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must complete all lessons in this section before accessing the quiz");

        verifyNoInteractions(questionRepository);
    }

    @Test
    void getQuizForStudentBySectionId_shouldThrowBadRequest_whenQuizHasNoQuestions() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(1L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(1L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of());

        // act + assert
        assertThatThrownBy(() ->
                questionService.getQuizForStudentBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Quiz has no questions yet");

        verifyNoInteractions(choiceRepository);
    }

    private CreateQuestionRequest validCreateQuestionRequest() {
        CreateQuestionRequest request = new CreateQuestionRequest();
        request.setContent("Question content");
        request.setOrderIndex(1);
        request.setChoices(List.of(
                choiceRequest("A", true),
                choiceRequest("B", false)
        ));
        return request;
    }

    private ChoiceRequest choiceRequest(String text, boolean correct) {
        ChoiceRequest request = new ChoiceRequest();
        request.setText(text);
        request.setCorrect(correct);
        return request;
    }

    private QuizResponse quizResponse(Long quizId, Long sectionId, Long courseId) {
        QuizResponse response = new QuizResponse();
        response.setId(quizId);
        response.setSectionId(sectionId);
        response.setCourseId(courseId);
        response.setTitle("Quiz " + quizId);
        response.setPassingScore(60);
        response.setMaxAttempts(3);
        return response;
    }
}