package com.global.lms.service;

import com.global.lms.dto.MessageResponse;
import com.global.lms.entity.*;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.repository.*;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class LessonCompletionService {

    private final LessonCompletionRepository lessonCompletionRepository;
    private final LessonRepository lessonRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final CourseProgressService courseProgressService;
    private final CertificateService certificateService;
    private final ProgressionService progressionService;

    public MessageResponse completeLesson(Long lessonId, CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = getStudentOrThrow(currentUser);

        Lesson lesson = getLessonOrThrow(lessonId);

        Course course = lesson.getSection().getCourse();

        validateLessonCompletionAccess(course, student.getId());

        progressionService.validateSectionUnlockedForStudent(lesson.getSection(), student.getId());

        if (lessonCompletionRepository.existsByStudentIdAndLessonId(student.getId(), lessonId)) {
            return new MessageResponse("Lesson completed successfully");
        }

        LessonCompletion completion = new LessonCompletion();
        completion.setStudent(student);
        completion.setLesson(lesson);
        completion.setCompletedAt(now());

        lessonCompletionRepository.save(completion);

        courseProgressService.refreshProgress(student, course);

        certificateService.issueCertificateIfCourseCompleted(student, course);

        return new MessageResponse("Lesson completed successfully");
    }

    private Lesson getLessonOrThrow(Long lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found"));
    }

    private User getStudentOrThrow(CustomUserDetails currentUser) {
        return userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }

    private void validateLessonCompletionAccess(Course course, Long studentId) {
        boolean isEnrolled = enrollmentRepository
                .existsByStudentIdAndCourseId(studentId, course.getId());

        if (!isEnrolled) {
            throw new BadRequestException("You must enroll in the course to complete its lessons");
        }

        if (course.getStatus() == CourseStatus.DRAFT) {
            throw new BadRequestException(
                    "This course is temporarily under review and will be available again soon."
            );
        }

        if (course.getStatus() != CourseStatus.PUBLISHED &&
                course.getStatus() != CourseStatus.ARCHIVED) {
            throw new BadRequestException("Lessons can only be completed for enrolled courses");
        }
    }

    private void validateStudent(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can complete lessons");
        }
    }

}