package com.global.lms.service;

import com.global.lms.dto.CertificateResponse;
import com.global.lms.entity.Certificate;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.CertificateMapper;
import com.global.lms.repository.*;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CertificateMapper certificateMapper;
    private final LessonRepository lessonRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final QuizRepository quizRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final CertificatePdfService certificatePdfService;

    public Certificate issueCertificateIfNotExists(User student, Course course) {
        return certificateRepository.findByStudentIdAndCourseId(student.getId(), course.getId())
                .orElseGet(() -> {
                    Certificate certificate = new Certificate();
                    certificate.setStudent(student);
                    certificate.setCourse(course);
                    certificate.setCertificateCode(generateCertificateCode());
                    certificate.setIssuedAt(now());
                    return certificateRepository.save(certificate);
                });
    }

    public void issueCertificateIfCourseCompleted(User student, Course course) {
        if (certificateRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            return;
        }

        long totalLessons = lessonRepository.countBySectionCourseId(course.getId());

        long completedLessons = lessonCompletionRepository
                .countByStudentIdAndLessonSectionCourseId(student.getId(), course.getId());

        long totalQuizzes = quizRepository.countBySectionCourseId(course.getId());

        long passedQuizzes = quizSubmissionRepository
                .countPassedQuizzesByStudentIdAndCourseId(student.getId(), course.getId());

        boolean lessonsCompleted = totalLessons > 0 && completedLessons >= totalLessons;
        boolean quizzesCompleted = passedQuizzes >= totalQuizzes;

        if (!lessonsCompleted || !quizzesCompleted) {
            return;
        }

        Certificate certificate = new Certificate();
        certificate.setStudent(student);
        certificate.setCourse(course);
        certificate.setCertificateCode(generateCertificateCode());
        certificate.setIssuedAt(now());

        certificateRepository.save(certificate);
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> getMyCertificates(CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        return certificateRepository.findByStudentIdOrderByIssuedAtDesc(student.getId())
                .stream()
                .map(certificateMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CertificateResponse getMyCourseCertificate(Long courseId,
                                                      CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        validateCertificateReadAccess(course, student.getId());

        Certificate certificate = certificateRepository.findByStudentIdAndCourseId(student.getId(), courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found for this course"));

        return certificateMapper.toResponse(certificate);
    }

    @Transactional(readOnly = true)
    public byte[] downloadMyCertificatePdf(Long certificateId,
                                           CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        Certificate certificate = certificateRepository
                .findByIdAndStudentId(certificateId, student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found"));

        validateCertificateReadAccess(certificate.getCourse(), student.getId());

        return certificatePdfService.generateCertificatePdf(certificate);
    }

    private void validateCertificateReadAccess(Course course, Long studentId) {
        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseId(studentId, course.getId());

        if (!isEnrolled) {
            throw new BadRequestException("You must enroll in the course to view its certificate");
        }

        if (course.getStatus() == CourseStatus.DRAFT) {
            throw new BadRequestException("This course is temporarily under review and certificate is not available right now");
        }

        if (course.getStatus() != CourseStatus.PUBLISHED && course.getStatus() != CourseStatus.ARCHIVED) {
            throw new BadRequestException("Certificate is available only for published or enrolled courses");
        }
    }

    private String generateCertificateCode() {
        return "CERT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    private void validateStudent(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can view certificates");
        }
    }
}