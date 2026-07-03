package com.global.lms.service;

import com.global.lms.dto.*;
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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class QuizSubmissionService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final ChoiceRepository choiceRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final SubmissionAnswerRepository submissionAnswerRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final CourseProgressService courseProgressService;
    private final CertificateService certificateService;

    public QuizSubmissionResultResponse submitQuizBySectionId(Long sectionId,
                                                              SubmitQuizRequest request,
                                                              CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = getStudentOrThrow(currentUser);

        Quiz quiz = getQuizBySectionIdOrThrow(sectionId);

        long quizId = quiz.getId();

        validateStudentQuizAccess(quiz, student.getId());

        List<Question> questions = questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId);

        if (questions.isEmpty()) {
            throw new BadRequestException("Quiz has no questions yet");
        }

        int usedAttempts = quizSubmissionRepository.countByStudentIdAndQuizId(student.getId(), quizId);

        if (usedAttempts >= quiz.getMaxAttempts()) {
            throw new BadRequestException("You have used all allowed attempts for this quiz");
        }

        Map<Long, SubmitAnswerRequest> answersByQuestionId =
                validateAndMapAnswers(request, questions);

        int correctAnswersCount = 0;

        QuizSubmission submission = new QuizSubmission();
        submission.setStudent(student);
        submission.setQuiz(quiz);
        submission.setAttemptNumber(usedAttempts + 1);
        submission.setSubmittedAt(now());

        Map<Long, Long> correctChoiceByQuestionId = new HashMap<>();
        List<SubmissionAnswer> submissionAnswers = new ArrayList<>();
        List<SubmissionAnswerResultResponse> answerResults = new ArrayList<>();

        for (Question question : questions) {
            SubmitAnswerRequest answerRequest = answersByQuestionId.get(question.getId());

            Choice selectedChoice = choiceRepository.findById(answerRequest.getSelectedChoiceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected choice not found"));

            if (!selectedChoice.getQuestion().getId().equals(question.getId())) {
                throw new BadRequestException("Selected choice does not belong to the provided question");
            }

            Choice correctChoice = choiceRepository.findByQuestionId(question.getId())
                    .stream()
                    .filter(Choice::isCorrect)
                    .findFirst()
                    .orElseThrow(() -> new BadRequestException("Question has no correct choice"));

            boolean correct = selectedChoice.isCorrect();

            if (correct) {
                correctAnswersCount++;
            }

            correctChoiceByQuestionId.put(question.getId(), correctChoice.getId());

            SubmissionAnswer submissionAnswer = new SubmissionAnswer();
            submissionAnswer.setSubmission(submission);
            submissionAnswer.setQuestion(question);
            submissionAnswer.setSelectedChoice(selectedChoice);
            submissionAnswer.setCorrect(correct);
            submissionAnswers.add(submissionAnswer);

            SubmissionAnswerResultResponse answerResult = new SubmissionAnswerResultResponse();
            answerResult.setQuestionId(question.getId());
            answerResult.setSelectedChoiceId(selectedChoice.getId());
            answerResult.setCorrectChoiceId(correctChoice.getId());
            answerResult.setCorrect(correct);
            answerResults.add(answerResult);
        }

        int score = calculateScore(correctAnswersCount, questions.size());
        boolean passed = score >= quiz.getPassingScore();

        submission.setScore(score);
        submission.setPassed(passed);

        QuizSubmission savedSubmission = quizSubmissionRepository.save(submission);
        submissionAnswerRepository.saveAll(submissionAnswers);

        courseProgressService.refreshProgress(student, quiz.getSection().getCourse());

        certificateService.issueCertificateIfCourseCompleted(student, quiz.getSection().getCourse());

        int bestScore = quizSubmissionRepository
                .findTopByStudentIdAndQuizIdOrderByScoreDescSubmittedAtDesc(student.getId(), quizId)
                .map(QuizSubmission::getScore)
                .orElse(score);

        int remainingAttempts = Math.max(
                quiz.getMaxAttempts() - savedSubmission.getAttemptNumber(),
                0
        );

        QuizSubmissionResultResponse response = new QuizSubmissionResultResponse();
        response.setSubmissionId(savedSubmission.getId());
        response.setQuizId(quiz.getId());
        response.setAttemptNumber(savedSubmission.getAttemptNumber());
        response.setScore(score);
        response.setPassingScore(quiz.getPassingScore());
        response.setPassed(passed);
        response.setBestScore(bestScore);
        response.setRemainingAttempts(remainingAttempts);
        response.setSubmittedAt(savedSubmission.getSubmittedAt());
        response.setAnswers(answerResults);

        return response;
    }

    @Transactional(readOnly = true)
    public MyQuizAttemptsResponse getMyQuizAttempts(Long sectionId,
                                                    CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = getStudentOrThrow(currentUser);

        Quiz quiz = getQuizBySectionIdOrThrow(sectionId);

        validateStudentQuizAccess(quiz, student.getId());

        int usedAttempts = quizSubmissionRepository
                .countByStudentIdAndQuizId(student.getId(), quiz.getId());

        int remainingAttempts = Math.max(
                quiz.getMaxAttempts() - usedAttempts,
                0
        );

        Integer bestScore = quizSubmissionRepository
                .findTopByStudentIdAndQuizIdOrderByScoreDescSubmittedAtDesc(student.getId(), quiz.getId())
                .map(QuizSubmission::getScore)
                .orElse(null);

        boolean passed = quizSubmissionRepository
                .existsByStudentIdAndQuizIdAndPassedTrue(student.getId(), quiz.getId());

        MyQuizAttemptsResponse response = new MyQuizAttemptsResponse();
        response.setQuizId(quiz.getId());
        response.setSectionId(sectionId);
        response.setMaxAttempts(quiz.getMaxAttempts());
        response.setUsedAttempts(usedAttempts);
        response.setRemainingAttempts(remainingAttempts);
        response.setBestScore(bestScore);
        response.setPassed(passed);

        return response;
    }

    @Transactional(readOnly = true)
    public List<MyQuizSubmissionResponse> getMyQuizSubmissions(Long sectionId,
                                                               CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = getStudentOrThrow(currentUser);

        Quiz quiz = getQuizBySectionIdOrThrow(sectionId);

        validateStudentQuizAccess(quiz, student.getId());

        List<QuizSubmission> submissions =
                quizSubmissionRepository.findByStudentIdAndQuizIdOrderByAttemptNumberAsc(
                        student.getId(), quiz.getId()
                );

        return submissions.stream().map(sub -> {

            List<SubmissionAnswer> answers =
                    submissionAnswerRepository.findBySubmissionId(sub.getId());

            List<SubmissionAnswerResultResponse> answerResponses =
                    answers.stream().map(a -> {
                        SubmissionAnswerResultResponse r = new SubmissionAnswerResultResponse();
                        r.setQuestionId(a.getQuestion().getId());
                        r.setSelectedChoiceId(a.getSelectedChoice().getId());

                        Long correctChoiceId = choiceRepository
                                .findByQuestionId(a.getQuestion().getId())
                                .stream()
                                .filter(Choice::isCorrect)
                                .findFirst()
                                .map(Choice::getId)
                                .orElse(null);

                        r.setCorrectChoiceId(correctChoiceId);
                        r.setCorrect(a.isCorrect());
                        return r;
                    }).toList();

            MyQuizSubmissionResponse response = new MyQuizSubmissionResponse();
            response.setSubmissionId(sub.getId());
            response.setAttemptNumber(sub.getAttemptNumber());
            response.setScore(sub.getScore());
            response.setPassed(sub.isPassed());
            response.setSubmittedAt(sub.getSubmittedAt());
            response.setAnswers(answerResponses);

            return response;

        }).toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<InstructorQuizSubmissionResponse> getQuizSubmissionsForInstructor(
            Long quizId,
            int page,
            int size,
            CustomUserDetails currentUser
    ) {

        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));

        validateAdminOrInstructorOwner(currentUser, quiz.getSection().getCourse());

        Pageable pageable = PageRequest.of(page, size);

        Page<QuizSubmission> submissionsPage =
                quizSubmissionRepository.findByQuizId(quizId, pageable);

        List<InstructorQuizSubmissionResponse> content =
                submissionsPage.getContent().stream().map(sub -> {
                    InstructorQuizSubmissionResponse r = new InstructorQuizSubmissionResponse();
                    r.setSubmissionId(sub.getId());
                    r.setStudentId(sub.getStudent().getId());
                    r.setStudentName(sub.getStudent().getFullName());
                    r.setAttemptNumber(sub.getAttemptNumber());
                    r.setScore(sub.getScore());
                    r.setPassed(sub.isPassed());
                    r.setSubmittedAt(sub.getSubmittedAt());
                    return r;
                }).toList();

        return new PagedResponse<>(
                content,
                submissionsPage.getNumber(),
                submissionsPage.getSize(),
                submissionsPage.getTotalElements(),
                submissionsPage.getTotalPages(),
                submissionsPage.isLast()
        );
    }

    public MessageResponse resetStudentQuizAttempts(Long quizId,
                                                    Long studentId,
                                                    CustomUserDetails currentUser) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));

        Course course = quiz.getSection().getCourse();

        validateAdminOrInstructorOwner(currentUser, course);

        User student = userRepository.findByIdAndActiveTrue(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), course.getId());

        if (!isEnrolled) {
            throw new BadRequestException("Student is not enrolled in this course");
        }

        List<QuizSubmission> submissions =
                quizSubmissionRepository.findByStudentIdAndQuizId(student.getId(), quiz.getId());

        if (submissions.isEmpty()) {
            return new MessageResponse("Student has no attempts to reset");
        }

        List<Long> submissionIds = submissions.stream()
                .map(QuizSubmission::getId)
                .toList();

        submissionAnswerRepository.deleteBySubmissionIdIn(submissionIds);

        quizSubmissionRepository.deleteByStudentIdAndQuizId(student.getId(), quiz.getId());

        return new MessageResponse("Student quiz attempts have been reset successfully");
    }

    private Quiz getQuizBySectionIdOrThrow(Long sectionId) {
        return quizRepository.findBySectionId(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found for this section"));
    }

    private User getStudentOrThrow(CustomUserDetails currentUser) {
        return userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }

    private Quiz getQuizOrThrow(Long quizId) {
        return quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
    }

    private Map<Long, SubmitAnswerRequest> validateAndMapAnswers(SubmitQuizRequest request,
                                                                 List<Question> questions) {
        Map<Long, SubmitAnswerRequest> answersByQuestionId = new HashMap<>();
        HashSet<Long> quizQuestionIds = new HashSet<>(
                questions.stream().map(Question::getId).toList()
        );

        for (SubmitAnswerRequest answer : request.getAnswers()) {
            if (!quizQuestionIds.contains(answer.getQuestionId())) {
                throw new BadRequestException("Answer contains a question that does not belong to this quiz");
            }

            if (answersByQuestionId.containsKey(answer.getQuestionId())) {
                throw new BadRequestException("Duplicate answer for the same question is not allowed");
            }

            answersByQuestionId.put(answer.getQuestionId(), answer);
        }

        if (answersByQuestionId.size() != questions.size()) {
            throw new BadRequestException("You must answer all quiz questions before submitting");
        }

        return answersByQuestionId;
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

    private int calculateScore(int correctAnswersCount, int totalQuestionsCount) {
        if (totalQuestionsCount == 0) {
            return 0;
        }

        double percentage = ((double) correctAnswersCount / totalQuestionsCount) * 100;
        return (int) Math.round(Math.min(percentage, 100.0));
    }

    private void validateStudentQuizAccess(Quiz quiz, Long studentId) {
        Section section = quiz.getSection();
        Course course = section.getCourse();

        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseId(studentId, course.getId());

        if (!isEnrolled) {
            throw new BadRequestException("You must enroll in the course to submit this quiz");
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
            throw new BadRequestException("You must complete all lessons in this section before submitting the quiz");
        }
    }

    private void validateStudent(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can submit quizzes");
        }
    }
}