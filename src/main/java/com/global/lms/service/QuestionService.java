package com.global.lms.service;

import com.global.lms.dto.*;
import com.global.lms.entity.*;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.QuizMapper;
import com.global.lms.repository.*;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class QuestionService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final ChoiceRepository choiceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final QuizMapper quizMapper;

    public QuestionResponse addQuestion(Long quizId,
                                        CreateQuestionRequest request,
                                        CustomUserDetails currentUser) {

        Quiz quiz = getQuizOrThrow(quizId);

        validateInstructorOwner(currentUser, quiz.getSection().getCourse());

        if (questionRepository.existsByQuizIdAndOrderIndex(quizId, request.getOrderIndex())) {
            throw new BadRequestException("Order index already exists in this quiz");
        }

        validateChoices(request.getChoices());

        Question question = new Question();
        question.setQuiz(quiz);
        question.setContent(request.getContent().trim());
        question.setOrderIndex(request.getOrderIndex());

        Question savedQuestion = questionRepository.save(question);

        List<Choice> choices = request.getChoices().stream().map(c -> {
            Choice choice = new Choice();
            choice.setQuestion(savedQuestion);
            choice.setText(c.getText().trim());
            choice.setCorrect(c.isCorrect());
            return choice;
        }).toList();

        choiceRepository.saveAll(choices);

        return mapQuestion(savedQuestion, choices, true);
    }

    @Transactional(readOnly = true)
    public QuizWithQuestionsResponse getQuizWithQuestionsForManagement(Long quizId,
                                                                       CustomUserDetails currentUser) {

        Quiz quiz = getQuizOrThrow(quizId);

        validateAdminOrInstructorOwner(currentUser, quiz.getSection().getCourse());

        boolean canSeeCorrect = currentUser.getUser().getRole() == Role.ADMIN
                || currentUser.getUser().getRole() == Role.INSTRUCTOR;

        List<Question> questions = questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId);

        List<QuestionResponse> questionResponses = questions.stream()
                .map(q -> {
                    List<Choice> choices = choiceRepository.findByQuestionId(q.getId());
                    return mapQuestion(q, choices, canSeeCorrect);
                })
                .toList();

        QuizWithQuestionsResponse response = new QuizWithQuestionsResponse();
        response.setQuiz(quizMapper.toResponse(quiz));
        response.setQuestions(questionResponses);

        return response;
    }

    @Transactional(readOnly = true)
    public QuizWithQuestionsResponse getQuizForStudentBySectionId(Long sectionId,
                                                                  CustomUserDetails currentUser) {
        validateStudent(currentUser);

        Quiz quiz = quizRepository.findBySectionId(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found for this section"));

        Course course = quiz.getSection().getCourse();

        validateStudentQuizAccess(quiz, currentUser.getId());

        List<Question> questions = questionRepository.findByQuizIdOrderByOrderIndexAsc(quiz.getId());

        if (questions.isEmpty()) {
            throw new BadRequestException("Quiz has no questions yet");
        }

        List<QuestionResponse> questionResponses = questions.stream()
                .map(question -> {
                    List<Choice> choices = choiceRepository.findByQuestionId(question.getId());
                    return mapQuestion(question, choices, false);
                })
                .toList();

        QuizWithQuestionsResponse response = new QuizWithQuestionsResponse();
        response.setQuiz(quizMapper.toResponse(quiz));
        response.setQuestions(questionResponses);

        return response;
    }

    private Quiz getQuizOrThrow(Long quizId) {
        return quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
    }

    private void validateChoices(List<ChoiceRequest> choices) {
        long correctCount = choices.stream().filter(ChoiceRequest::isCorrect).count();

        if (correctCount != 1) {
            throw new BadRequestException("Exactly one correct answer is required");
        }
    }

    private QuestionResponse mapQuestion(Question question,
                                         List<Choice> choices,
                                         boolean includeCorrect) {

        QuestionResponse response = new QuestionResponse();
        response.setId(question.getId());
        response.setContent(question.getContent());
        response.setOrderIndex(question.getOrderIndex());

        List<ChoiceResponse> choiceResponses = choices.stream().map(c -> {
            ChoiceResponse cr = new ChoiceResponse();
            cr.setId(c.getId());
            cr.setText(c.getText());
            cr.setIsCorrect(includeCorrect ? c.isCorrect() : null);
            return cr;
        }).toList();

        response.setChoices(choiceResponses);
        return response;
    }

    private void validateInstructorOwner(CustomUserDetails currentUser, Course course) {
        if (currentUser.getUser().getRole() != Role.INSTRUCTOR) {
            throw new AccessDeniedException("Only instructors can perform this action");
        }

        if (!course.getInstructor().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You are not allowed to manage this quiz");
        }
    }

    private void validateAdminOrInstructorOwner(CustomUserDetails currentUser, Course course) {
        Role role = currentUser.getUser().getRole();

        if (role == Role.ADMIN) {
            return;
        }

        if (role == Role.INSTRUCTOR && course.getInstructor().getId().equals(currentUser.getId())) {
            return;
        }

        throw new AccessDeniedException("You are not allowed to view this quiz");
    }

    private void validateStudentQuizAccess(Quiz quiz, Long studentId) {
        Section section = quiz.getSection();
        Course course = section.getCourse();

        boolean isEnrolled = enrollmentRepository
                .existsByStudentIdAndCourseId(studentId, course.getId());

        if (!isEnrolled) {
            throw new BadRequestException("You must enroll in the course to access this quiz");
        }

        if (course.getStatus() == CourseStatus.DRAFT) {
            throw new BadRequestException(
                    "This course is temporarily under review and quizzes are not available right now."
            );
        }

        if (course.getStatus() != CourseStatus.PUBLISHED &&
                course.getStatus() != CourseStatus.ARCHIVED) {
            throw new BadRequestException("Quiz is available only for published or enrolled courses");
        }

        long totalSectionLessons = lessonRepository.countBySectionId(section.getId());

        if (totalSectionLessons == 0) {
            throw new BadRequestException("This section has no lessons to complete before the quiz");
        }

        long completedSectionLessons = lessonCompletionRepository
                .countByStudentIdAndLessonSectionId(studentId, section.getId());

        if (completedSectionLessons < totalSectionLessons) {
            throw new BadRequestException("You must complete all lessons in this section before accessing the quiz");
        }
    }

    private void validateStudent(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can access this quiz endpoint");
        }
    }
}