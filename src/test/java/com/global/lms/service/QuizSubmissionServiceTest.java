package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.InstructorQuizSubmissionResponse;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.MyQuizAttemptsResponse;
import com.global.lms.dto.MyQuizSubmissionResponse;
import com.global.lms.dto.PagedResponse;
import com.global.lms.dto.QuizSubmissionResultResponse;
import com.global.lms.dto.SubmissionAnswerResultResponse;
import com.global.lms.dto.SubmitAnswerRequest;
import com.global.lms.dto.SubmitQuizRequest;
import com.global.lms.entity.Choice;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Question;
import com.global.lms.entity.Quiz;
import com.global.lms.entity.QuizSubmission;
import com.global.lms.entity.Role;
import com.global.lms.entity.Section;
import com.global.lms.entity.SubmissionAnswer;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.repository.ChoiceRepository;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.LessonCompletionRepository;
import com.global.lms.repository.LessonRepository;
import com.global.lms.repository.QuestionRepository;
import com.global.lms.repository.QuizRepository;
import com.global.lms.repository.QuizSubmissionRepository;
import com.global.lms.repository.SubmissionAnswerRepository;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuizSubmissionServiceTest {

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ChoiceRepository choiceRepository;

    @Mock
    private QuizSubmissionRepository quizSubmissionRepository;

    @Mock
    private SubmissionAnswerRepository submissionAnswerRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private LessonCompletionRepository lessonCompletionRepository;

    @Mock
    private CourseProgressService courseProgressService;

    @Mock
    private CertificateService certificateService;

    @InjectMocks
    private QuizSubmissionService quizSubmissionService;

    @Test
    void submitQuizBySectionId_shouldSubmitAndPass_whenAllAnswersAreCorrect() {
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
        quiz.setPassingScore(60);
        quiz.setMaxAttempts(3);

        Question q1 = TestDataFactory.question(11L, quiz, 1);
        Question q2 = TestDataFactory.question(12L, quiz, 2);

        Choice q1Correct = TestDataFactory.choice(111L, q1, true);
        Choice q1Wrong = TestDataFactory.choice(112L, q1, false);
        Choice q2Correct = TestDataFactory.choice(121L, q2, true);
        Choice q2Wrong = TestDataFactory.choice(122L, q2, false);

        SubmitQuizRequest request = submitRequest(
                answer(q1.getId(), q1Correct.getId()),
                answer(q2.getId(), q2Correct.getId())
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(2L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(2L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(q1, q2));

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0);

        when(choiceRepository.findById(q1Correct.getId()))
                .thenReturn(Optional.of(q1Correct));

        when(choiceRepository.findById(q2Correct.getId()))
                .thenReturn(Optional.of(q2Correct));

        when(choiceRepository.findByQuestionId(q1.getId()))
                .thenReturn(List.of(q1Wrong, q1Correct));

        when(choiceRepository.findByQuestionId(q2.getId()))
                .thenReturn(List.of(q2Wrong, q2Correct));

        when(quizSubmissionRepository.save(any(QuizSubmission.class)))
                .thenAnswer(invocation -> {
                    QuizSubmission submission = invocation.getArgument(0);
                    submission.setId(500L);
                    return submission;
                });

        QuizSubmission bestSubmission = new QuizSubmission();
        bestSubmission.setScore(100);

        when(quizSubmissionRepository.findTopByStudentIdAndQuizIdOrderByScoreDescSubmittedAtDesc(studentId, quizId))
                .thenReturn(Optional.of(bestSubmission));

        // act
        QuizSubmissionResultResponse result =
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser);

        // assert
        assertThat(result.getSubmissionId()).isEqualTo(500L);
        assertThat(result.getQuizId()).isEqualTo(quizId);
        assertThat(result.getAttemptNumber()).isEqualTo(1);
        assertThat(result.getScore()).isEqualTo(100);
        assertThat(result.getPassingScore()).isEqualTo(60);
        assertThat(result.isPassed()).isTrue();
        assertThat(result.getBestScore()).isEqualTo(100);
        assertThat(result.getRemainingAttempts()).isEqualTo(2);
        assertThat(result.getSubmittedAt()).isNotNull();

        assertThat(result.getAnswers()).hasSize(2);
        assertThat(result.getAnswers().get(0).isCorrect()).isTrue();
        assertThat(result.getAnswers().get(1).isCorrect()).isTrue();

        verify(quizSubmissionRepository).save(any(QuizSubmission.class));
        verify(submissionAnswerRepository).saveAll(any());
        verify(courseProgressService).refreshProgress(student, course);
        verify(certificateService).issueCertificateIfCourseCompleted(student, course);
    }

    @Test
    void submitQuizBySectionId_shouldSubmitAndFail_whenOnlyOneAnswerIsCorrect() {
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
        quiz.setPassingScore(60);
        quiz.setMaxAttempts(3);

        Question q1 = TestDataFactory.question(11L, quiz, 1);
        Question q2 = TestDataFactory.question(12L, quiz, 2);

        Choice q1Correct = TestDataFactory.choice(111L, q1, true);
        Choice q1Wrong = TestDataFactory.choice(112L, q1, false);
        Choice q2Correct = TestDataFactory.choice(121L, q2, true);
        Choice q2Wrong = TestDataFactory.choice(122L, q2, false);

        SubmitQuizRequest request = submitRequest(
                answer(q1.getId(), q1Correct.getId()),
                answer(q2.getId(), q2Wrong.getId())
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(2L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(2L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(q1, q2));

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(1);

        when(choiceRepository.findById(q1Correct.getId()))
                .thenReturn(Optional.of(q1Correct));

        when(choiceRepository.findById(q2Wrong.getId()))
                .thenReturn(Optional.of(q2Wrong));

        when(choiceRepository.findByQuestionId(q1.getId()))
                .thenReturn(List.of(q1Wrong, q1Correct));

        when(choiceRepository.findByQuestionId(q2.getId()))
                .thenReturn(List.of(q2Wrong, q2Correct));

        when(quizSubmissionRepository.save(any(QuizSubmission.class)))
                .thenAnswer(invocation -> {
                    QuizSubmission submission = invocation.getArgument(0);
                    submission.setId(501L);
                    return submission;
                });

        QuizSubmission bestSubmission = new QuizSubmission();
        bestSubmission.setScore(50);

        when(quizSubmissionRepository.findTopByStudentIdAndQuizIdOrderByScoreDescSubmittedAtDesc(studentId, quizId))
                .thenReturn(Optional.of(bestSubmission));

        // act
        QuizSubmissionResultResponse result =
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser);

        // assert
        assertThat(result.getSubmissionId()).isEqualTo(501L);
        assertThat(result.getAttemptNumber()).isEqualTo(2);
        assertThat(result.getScore()).isEqualTo(50);
        assertThat(result.isPassed()).isFalse();
        assertThat(result.getBestScore()).isEqualTo(50);
        assertThat(result.getRemainingAttempts()).isEqualTo(1);

        assertThat(result.getAnswers()).hasSize(2);
        assertThat(result.getAnswers().get(0).isCorrect()).isTrue();
        assertThat(result.getAnswers().get(1).isCorrect()).isFalse();

        verify(courseProgressService).refreshProgress(student, course);
        verify(certificateService).issueCertificateIfCourseCompleted(student, course);
    }

    @Test
    void submitQuizBySectionId_shouldAllowEnrolledStudent_whenCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        Question question = TestDataFactory.question(11L, quiz, 1);
        Choice correctChoice = TestDataFactory.choice(111L, question, true);

        SubmitQuizRequest request = submitRequest(
                answer(question.getId(), correctChoice.getId())
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0);

        when(choiceRepository.findById(correctChoice.getId()))
                .thenReturn(Optional.of(correctChoice));

        when(choiceRepository.findByQuestionId(question.getId()))
                .thenReturn(List.of(correctChoice));

        when(quizSubmissionRepository.save(any(QuizSubmission.class)))
                .thenAnswer(invocation -> {
                    QuizSubmission submission = invocation.getArgument(0);
                    submission.setId(500L);
                    return submission;
                });

        when(quizSubmissionRepository.findTopByStudentIdAndQuizIdOrderByScoreDescSubmittedAtDesc(studentId, quizId))
                .thenReturn(Optional.empty());

        // act
        QuizSubmissionResultResponse result =
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser);

        // assert
        assertThat(result.getScore()).isEqualTo(100);
        assertThat(result.isPassed()).isTrue();
        assertThat(result.getAttemptNumber()).isEqualTo(1);
        assertThat(result.getRemainingAttempts()).isEqualTo(2);

        verify(quizSubmissionRepository).save(any(QuizSubmission.class));
        verify(courseProgressService).refreshProgress(student, course);
        verify(certificateService).issueCertificateIfCourseCompleted(student, course);
    }

    @Test
    void submitQuizBySectionId_shouldSaveSubmissionAnswersWithCorrectFields() {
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

        Question question = TestDataFactory.question(11L, quiz, 1);
        Choice selectedChoice = TestDataFactory.choice(111L, question, true);

        SubmitQuizRequest request = submitRequest(
                answer(question.getId(), selectedChoice.getId())
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0, 1);

        when(choiceRepository.findById(selectedChoice.getId()))
                .thenReturn(Optional.of(selectedChoice));

        when(choiceRepository.findByQuestionId(question.getId()))
                .thenReturn(List.of(selectedChoice));

        when(quizSubmissionRepository.save(any(QuizSubmission.class)))
                .thenAnswer(invocation -> {
                    QuizSubmission submission = invocation.getArgument(0);
                    submission.setId(500L);
                    return submission;
                });

        when(quizSubmissionRepository.findTopByStudentIdAndQuizIdOrderByScoreDescSubmittedAtDesc(studentId, quizId))
                .thenReturn(Optional.empty());

        ArgumentCaptor<List<SubmissionAnswer>> answersCaptor =
                ArgumentCaptor.forClass(List.class);

        // act
        quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser);

        // assert
        verify(submissionAnswerRepository).saveAll(answersCaptor.capture());

        List<SubmissionAnswer> savedAnswers = answersCaptor.getValue();

        assertThat(savedAnswers).hasSize(1);
        assertThat(savedAnswers.get(0).getQuestion()).isEqualTo(question);
        assertThat(savedAnswers.get(0).getSelectedChoice()).isEqualTo(selectedChoice);
        assertThat(savedAnswers.get(0).isCorrect()).isTrue();
        assertThat(savedAnswers.get(0).getSubmission()).isNotNull();
    }

    @Test
    void submitQuizBySectionId_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        SubmitQuizRequest request = submitRequest();

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(100L, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can submit quizzes");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(quizRepository);
        verifyNoInteractions(quizSubmissionRepository);
    }

    @Test
    void submitQuizBySectionId_shouldThrowResourceNotFound_whenStudentDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long sectionId = 100L;

        CustomUserDetails currentUser =
                TestDataFactory.currentUser(studentId, Role.STUDENT);

        SubmitQuizRequest request = submitRequest();

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student not found");

        verifyNoInteractions(quizRepository);
    }

    @Test
    void submitQuizBySectionId_shouldThrowResourceNotFound_whenQuizDoesNotExistForSection() {
        // arrange
        Long studentId = 1L;
        Long sectionId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        SubmitQuizRequest request = submitRequest();

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found for this section");

        verifyNoInteractions(questionRepository);
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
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

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, submitRequest(), currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must enroll in the course to submit this quiz");

        verifyNoInteractions(questionRepository);
        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenCourseIsDraft() {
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

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, submitRequest(), currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This course is temporarily under review and quizzes are not available right now.");

        verifyNoInteractions(questionRepository);
        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenSectionHasNoLessons() {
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

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(0L);

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, submitRequest(), currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This section has no lessons to complete before the quiz");

        verifyNoInteractions(questionRepository);
        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenStudentDidNotCompleteAllSectionLessons() {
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

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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
                quizSubmissionService.submitQuizBySectionId(sectionId, submitRequest(), currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must complete all lessons in this section before submitting the quiz");

        verifyNoInteractions(questionRepository);
        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenQuizHasNoQuestions() {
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

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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
                quizSubmissionService.submitQuizBySectionId(sectionId, submitRequest(), currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Quiz has no questions yet");

        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenMaxAttemptsUsed() {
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
        quiz.setMaxAttempts(3);

        Question question = TestDataFactory.question(11L, quiz, 1);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(3);

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, submitRequest(), currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You have used all allowed attempts for this quiz");

        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenAnswerContainsQuestionOutsideQuiz() {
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

        Question question = TestDataFactory.question(11L, quiz, 1);

        SubmitQuizRequest request = submitRequest(
                answer(999L, 111L)
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0);

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Answer contains a question that does not belong to this quiz");

        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenDuplicateAnswerForSameQuestion() {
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

        Question question = TestDataFactory.question(11L, quiz, 1);

        SubmitQuizRequest request = submitRequest(
                answer(question.getId(), 111L),
                answer(question.getId(), 112L)
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0);

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Duplicate answer for the same question is not allowed");

        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenNotAllQuestionsAreAnswered() {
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

        Question q1 = TestDataFactory.question(11L, quiz, 1);
        Question q2 = TestDataFactory.question(12L, quiz, 2);

        SubmitQuizRequest request = submitRequest(
                answer(q1.getId(), 111L)
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(1L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(1L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(q1, q2));

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0);

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must answer all quiz questions before submitting");

        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowResourceNotFound_whenSelectedChoiceDoesNotExist() {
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

        Question question = TestDataFactory.question(11L, quiz, 1);

        SubmitQuizRequest request = submitRequest(
                answer(question.getId(), 111L)
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0);

        when(choiceRepository.findById(111L))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Selected choice not found");

        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenSelectedChoiceBelongsToAnotherQuestion() {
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

        Question q1 = TestDataFactory.question(11L, quiz, 1);
        Question q2 = TestDataFactory.question(12L, quiz, 2);

        Choice q2Choice = TestDataFactory.choice(121L, q2, true);

        SubmitQuizRequest request = submitRequest(
                answer(q1.getId(), q2Choice.getId())
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(1L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(1L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(q1));

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0);

        when(choiceRepository.findById(q2Choice.getId()))
                .thenReturn(Optional.of(q2Choice));

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Selected choice does not belong to the provided question");

        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void submitQuizBySectionId_shouldThrowBadRequest_whenQuestionHasNoCorrectChoice() {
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

        Question question = TestDataFactory.question(11L, quiz, 1);
        Choice wrongChoice = TestDataFactory.choice(111L, question, false);

        SubmitQuizRequest request = submitRequest(
                answer(question.getId(), wrongChoice.getId())
        );

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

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

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(0);

        when(choiceRepository.findById(wrongChoice.getId()))
                .thenReturn(Optional.of(wrongChoice));

        when(choiceRepository.findByQuestionId(question.getId()))
                .thenReturn(List.of(wrongChoice));

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Question has no correct choice");

        verify(quizSubmissionRepository, never()).save(any());
    }

    @Test
    void getMyQuizAttempts_shouldReturnAttemptsSummary() {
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
        quiz.setMaxAttempts(3);

        QuizSubmission bestSubmission = new QuizSubmission();
        bestSubmission.setScore(80);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(2L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(2L);

        when(quizSubmissionRepository.countByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(2);

        when(quizSubmissionRepository.findTopByStudentIdAndQuizIdOrderByScoreDescSubmittedAtDesc(studentId, quizId))
                .thenReturn(Optional.of(bestSubmission));

        when(quizSubmissionRepository.existsByStudentIdAndQuizIdAndPassedTrue(studentId, quizId))
                .thenReturn(true);

        // act
        MyQuizAttemptsResponse result =
                quizSubmissionService.getMyQuizAttempts(sectionId, currentUser);

        // assert
        assertThat(result.getQuizId()).isEqualTo(quizId);
        assertThat(result.getSectionId()).isEqualTo(sectionId);
        assertThat(result.getMaxAttempts()).isEqualTo(3);
        assertThat(result.getUsedAttempts()).isEqualTo(2);
        assertThat(result.getRemainingAttempts()).isEqualTo(1);
        assertThat(result.getBestScore()).isEqualTo(80);
        assertThat(result.isPassed()).isTrue();
    }

    @Test
    void getMyQuizSubmissions_shouldReturnStudentSubmissionsWithAnswers() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long submissionId = 500L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        Question question = TestDataFactory.question(11L, quiz, 1);
        Choice correctChoice = TestDataFactory.choice(111L, question, true);

        QuizSubmission submission = new QuizSubmission();
        submission.setId(submissionId);
        submission.setStudent(student);
        submission.setQuiz(quiz);
        submission.setAttemptNumber(1);
        submission.setScore(100);
        submission.setPassed(true);
        submission.setSubmittedAt(LocalDateTime.now());

        SubmissionAnswer submissionAnswer = new SubmissionAnswer();
        submissionAnswer.setSubmission(submission);
        submissionAnswer.setQuestion(question);
        submissionAnswer.setSelectedChoice(correctChoice);
        submissionAnswer.setCorrect(true);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.countBySectionId(sectionId))
                .thenReturn(1L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(1L);

        when(quizSubmissionRepository.findByStudentIdAndQuizIdOrderByAttemptNumberAsc(studentId, quizId))
                .thenReturn(List.of(submission));

        when(submissionAnswerRepository.findBySubmissionId(submissionId))
                .thenReturn(List.of(submissionAnswer));

        when(choiceRepository.findByQuestionId(question.getId()))
                .thenReturn(List.of(correctChoice));

        // act
        List<MyQuizSubmissionResponse> result =
                quizSubmissionService.getMyQuizSubmissions(sectionId, currentUser);

        // assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSubmissionId()).isEqualTo(submissionId);
        assertThat(result.get(0).getAttemptNumber()).isEqualTo(1);
        assertThat(result.get(0).getScore()).isEqualTo(100);
        assertThat(result.get(0).isPassed()).isTrue();

        assertThat(result.get(0).getAnswers()).hasSize(1);
        assertThat(result.get(0).getAnswers().get(0).getQuestionId()).isEqualTo(question.getId());
        assertThat(result.get(0).getAnswers().get(0).getSelectedChoiceId()).isEqualTo(correctChoice.getId());
        assertThat(result.get(0).getAnswers().get(0).getCorrectChoiceId()).isEqualTo(correctChoice.getId());
        assertThat(result.get(0).getAnswers().get(0).isCorrect()).isTrue();
    }

    @Test
    void getQuizSubmissionsForInstructor_shouldReturnPagedSubmissions_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long studentId = 1L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long submissionId = 500L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        User student = TestDataFactory.user(studentId, Role.STUDENT);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        QuizSubmission submission = new QuizSubmission();
        submission.setId(submissionId);
        submission.setStudent(student);
        submission.setQuiz(quiz);
        submission.setAttemptNumber(1);
        submission.setScore(90);
        submission.setPassed(true);
        submission.setSubmittedAt(LocalDateTime.now());

        PageRequest pageable = PageRequest.of(0, 10);
        PageImpl<QuizSubmission> submissionsPage =
                new PageImpl<>(List.of(submission), pageable, 1);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizSubmissionRepository.findByQuizId(quizId, pageable))
                .thenReturn(submissionsPage);

        // act
        PagedResponse<InstructorQuizSubmissionResponse> result =
                quizSubmissionService.getQuizSubmissionsForInstructor(
                        quizId,
                        0,
                        10,
                        currentUser
                );

        // assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getSubmissionId()).isEqualTo(submissionId);
        assertThat(result.getContent().get(0).getStudentId()).isEqualTo(studentId);
        assertThat(result.getContent().get(0).getStudentName()).isEqualTo(student.getFullName());
        assertThat(result.getContent().get(0).getScore()).isEqualTo(90);
        assertThat(result.getPage()).isEqualTo(0);
        assertThat(result.getSize()).isEqualTo(10);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void getQuizSubmissionsForInstructor_shouldAllowAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        PageRequest pageable = PageRequest.of(0, 10);
        PageImpl<QuizSubmission> submissionsPage =
                new PageImpl<>(List.of(), pageable, 0);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(quizSubmissionRepository.findByQuizId(quizId, pageable))
                .thenReturn(submissionsPage);

        // act
        PagedResponse<InstructorQuizSubmissionResponse> result =
                quizSubmissionService.getQuizSubmissionsForInstructor(
                        quizId,
                        0,
                        10,
                        currentUser
                );

        // assert
        assertThat(result.getContent()).isEmpty();

        verify(quizSubmissionRepository).findByQuizId(quizId, pageable);
    }

    @Test
    void getQuizSubmissionsForInstructor_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
        // arrange
        Long ownerInstructorId = 2L;
        Long otherInstructorId = 3L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User ownerInstructor = TestDataFactory.user(ownerInstructorId, Role.INSTRUCTOR);
        User otherInstructor = TestDataFactory.user(otherInstructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, ownerInstructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(otherInstructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.getQuizSubmissionsForInstructor(
                        quizId,
                        0,
                        10,
                        currentUser
                )
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view this quiz");

        verifyNoInteractions(quizSubmissionRepository);
    }

    @Test
    void getQuizSubmissionsForInstructor_shouldThrowResourceNotFound_whenQuizDoesNotExist() {
        // arrange
        Long quizId = 1000L;
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.ADMIN);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.getQuizSubmissionsForInstructor(
                        quizId,
                        0,
                        10,
                        currentUser
                )
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz not found");

        verifyNoInteractions(quizSubmissionRepository);
    }

    @Test
    void resetStudentQuizAttempts_shouldResetAttempts_whenAdminAndAttemptsExist() {
        // arrange
        Long adminId = 1L;
        Long studentId = 2L;
        Long instructorId = 3L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        QuizSubmission submission1 = new QuizSubmission();
        submission1.setId(501L);
        submission1.setStudent(student);
        submission1.setQuiz(quiz);

        QuizSubmission submission2 = new QuizSubmission();
        submission2.setId(502L);
        submission2.setStudent(student);
        submission2.setQuiz(quiz);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(quizSubmissionRepository.findByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(List.of(submission1, submission2));

        // act
        MessageResponse response =
                quizSubmissionService.resetStudentQuizAttempts(quizId, studentId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Student quiz attempts have been reset successfully");

        verify(submissionAnswerRepository).deleteBySubmissionIdIn(List.of(501L, 502L));
        verify(quizSubmissionRepository).deleteByStudentIdAndQuizId(studentId, quizId);
    }

    @Test
    void resetStudentQuizAttempts_shouldReturnMessage_whenStudentHasNoAttempts() {
        // arrange
        Long instructorId = 3L;
        Long studentId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        User student = TestDataFactory.user(studentId, Role.STUDENT);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(quizSubmissionRepository.findByStudentIdAndQuizId(studentId, quizId))
                .thenReturn(List.of());

        // act
        MessageResponse response =
                quizSubmissionService.resetStudentQuizAttempts(quizId, studentId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Student has no attempts to reset");

        verifyNoInteractions(submissionAnswerRepository);
        verify(quizSubmissionRepository, never()).deleteByStudentIdAndQuizId(studentId, quizId);
    }

    @Test
    void resetStudentQuizAttempts_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
        // arrange
        Long adminId = 1L;
        Long studentId = 2L;
        Long instructorId = 3L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.resetStudentQuizAttempts(quizId, studentId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Student is not enrolled in this course");

        verifyNoInteractions(submissionAnswerRepository);
        verify(quizSubmissionRepository, never()).deleteByStudentIdAndQuizId(studentId, quizId);
    }

    @Test
    void resetStudentQuizAttempts_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
        // arrange
        Long ownerInstructorId = 3L;
        Long otherInstructorId = 4L;
        Long studentId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User ownerInstructor = TestDataFactory.user(ownerInstructorId, Role.INSTRUCTOR);
        User otherInstructor = TestDataFactory.user(otherInstructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, ownerInstructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(otherInstructor);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.resetStudentQuizAttempts(quizId, studentId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view this quiz");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(submissionAnswerRepository);
    }

    @Test
    void resetStudentQuizAttempts_shouldThrowResourceNotFound_whenStudentDoesNotExist() {
        // arrange
        Long adminId = 1L;
        Long studentId = 2L;
        Long instructorId = 3L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                quizSubmissionService.resetStudentQuizAttempts(quizId, studentId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student not found");

        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(submissionAnswerRepository);
    }

    private SubmitQuizRequest submitRequest(SubmitAnswerRequest... answers) {
        SubmitQuizRequest request = new SubmitQuizRequest();
        request.setAnswers(List.of(answers));
        return request;
    }

    private SubmitAnswerRequest answer(Long questionId, Long selectedChoiceId) {
        SubmitAnswerRequest answer = new SubmitAnswerRequest();
        answer.setQuestionId(questionId);
        answer.setSelectedChoiceId(selectedChoiceId);
        return answer;
    }
}