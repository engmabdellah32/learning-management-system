package com.global.lms.service;

import com.global.lms.dto.CreateQuizRequest;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.QuizResponse;
import com.global.lms.dto.UpdateQuizRequest;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Quiz;
import com.global.lms.entity.Role;
import com.global.lms.entity.Section;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.DuplicateResourceException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.QuizMapper;
import com.global.lms.repository.QuizRepository;
import com.global.lms.repository.QuizSubmissionRepository;
import com.global.lms.repository.SectionRepository;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class QuizService {

    private final QuizRepository quizRepository;
    private final SectionRepository sectionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final QuizMapper quizMapper;
    private final CourseWorkflowService courseWorkflowService;

    public QuizResponse createQuiz(Long sectionId,
                                   CreateQuizRequest request,
                                   CustomUserDetails currentUser) {
        Section section = getSectionOrThrow(sectionId);

        Course course = section.getCourse();

        validateInstructorOwner(currentUser, course);

        if (quizRepository.existsBySectionId(sectionId)) {
            throw new DuplicateResourceException("This section already has a quiz");
        }

        Quiz quiz = new Quiz();
        quiz.setSection(section);
        quiz.setTitle(request.getTitle().trim());
        quiz.setDescription(normalize(request.getDescription()));
        quiz.setPassingScore(request.getPassingScore());
        quiz.setMaxAttempts(request.getMaxAttempts());
        quiz.setCreatedAt(now());
        quiz.setUpdatedAt(now());

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        Quiz savedQuiz = quizRepository.save(quiz);
        return quizMapper.toResponse(savedQuiz);
    }

    @Transactional(readOnly = true)
    public QuizResponse getQuizForManagementBySectionId(Long sectionId,
                                                        CustomUserDetails currentUser) {
        Section section = getSectionOrThrow(sectionId);

        Course course = section.getCourse();

        validateAdminOrInstructorOwner(currentUser, course);

        Quiz quiz = quizRepository.findBySectionId(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found for this section"));

        return quizMapper.toResponse(quiz);
    }

    @Transactional(readOnly = true)
    public QuizResponse getQuizForManagement(Long quizId, CustomUserDetails currentUser) {
        Quiz quiz = getQuizOrThrow(quizId);

        validateAdminOrInstructorOwner(currentUser, quiz.getSection().getCourse());

        return quizMapper.toResponse(quiz);
    }

    public QuizResponse updateQuiz(Long quizId,
                                   UpdateQuizRequest request,
                                   CustomUserDetails currentUser) {
        Quiz quiz = getQuizOrThrow(quizId);
        Course course = quiz.getSection().getCourse();

        validateInstructorOwner(currentUser, course);

        if (request.getTitle() != null) {
            if (request.getTitle().isBlank()) {
                throw new BadRequestException("Quiz title cannot be blank");
            }
            quiz.setTitle(request.getTitle().trim());
        }

        if (request.getDescription() != null) {
            quiz.setDescription(normalize(request.getDescription()));
        }

        if (request.getPassingScore() != null) {
            quiz.setPassingScore(request.getPassingScore());
        }

        if (request.getMaxAttempts() != null) {
            quiz.setMaxAttempts(request.getMaxAttempts());
        }

        quiz.setUpdatedAt(now());

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        Quiz updatedQuiz = quizRepository.save(quiz);
        return quizMapper.toResponse(updatedQuiz);
    }

    public MessageResponse deleteQuiz(Long quizId,
                                      CustomUserDetails currentUser) {
        Quiz quiz = getQuizOrThrow(quizId);
        Course course = quiz.getSection().getCourse();

        validateInstructorOwner(currentUser, course);

        if (quizSubmissionRepository.existsByQuizId(quizId)) {
            throw new BadRequestException("Quiz cannot be deleted because it has submissions");
        }

        quizRepository.delete(quiz);

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        return new MessageResponse("Quiz deleted successfully");
    }

    private Section getSectionOrThrow(Long sectionId) {
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section not found"));
    }

    private Quiz getQuizOrThrow(Long quizId) {
        return quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));
    }

    private void validateInstructorOwner(CustomUserDetails currentUser, Course course) {
        if (currentUser.getUser().getRole() != Role.INSTRUCTOR) {
            throw new AccessDeniedException("Only instructors can perform this action");
        }

        if (!course.getInstructor().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You are not allowed to manage this course quiz");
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

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}