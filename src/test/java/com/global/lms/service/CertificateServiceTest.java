package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.CertificateResponse;
import com.global.lms.entity.Certificate;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.CertificateMapper;
import com.global.lms.repository.CertificateRepository;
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
class CertificateServiceTest {

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private CertificateMapper certificateMapper;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private LessonCompletionRepository lessonCompletionRepository;

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private QuizSubmissionRepository quizSubmissionRepository;

    @Mock
    private CertificatePdfService certificatePdfService;

    @InjectMocks
    private CertificateService certificateService;

    @Test
    void issueCertificateIfNotExists_shouldReturnExistingCertificate_whenCertificateAlreadyExists() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        Certificate existingCertificate =
                TestDataFactory.certificate(100L, student, course);

        when(certificateRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(existingCertificate));

        // act
        Certificate result =
                certificateService.issueCertificateIfNotExists(student, course);

        // assert
        assertThat(result).isEqualTo(existingCertificate);

        verify(certificateRepository, never()).save(any());
    }

    @Test
    void issueCertificateIfNotExists_shouldCreateCertificate_whenCertificateDoesNotExist() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(certificateRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.empty());

        when(certificateRepository.save(any(Certificate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ArgumentCaptor<Certificate> certificateCaptor =
                ArgumentCaptor.forClass(Certificate.class);

        // act
        Certificate result =
                certificateService.issueCertificateIfNotExists(student, course);

        // assert
        verify(certificateRepository).save(certificateCaptor.capture());

        Certificate savedCertificate = certificateCaptor.getValue();

        assertThat(result).isEqualTo(savedCertificate);
        assertThat(savedCertificate.getStudent()).isEqualTo(student);
        assertThat(savedCertificate.getCourse()).isEqualTo(course);
        assertThat(savedCertificate.getCertificateCode())
                .startsWith("CERT-")
                .hasSize(21);
        assertThat(savedCertificate.getIssuedAt()).isNotNull();
    }

    @Test
    void issueCertificateIfCourseCompleted_shouldDoNothing_whenCertificateAlreadyExists() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(certificateRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        // act
        certificateService.issueCertificateIfCourseCompleted(student, course);

        // assert
        verify(certificateRepository, never()).save(any());
        verifyNoInteractions(lessonRepository);
        verifyNoInteractions(lessonCompletionRepository);
        verifyNoInteractions(quizRepository);
        verifyNoInteractions(quizSubmissionRepository);
    }

    @Test
    void issueCertificateIfCourseCompleted_shouldCreateCertificate_whenAllLessonsAndQuizzesCompleted() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(certificateRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(5L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(5L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(2L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(2L);

        ArgumentCaptor<Certificate> certificateCaptor =
                ArgumentCaptor.forClass(Certificate.class);

        // act
        certificateService.issueCertificateIfCourseCompleted(student, course);

        // assert
        verify(certificateRepository).save(certificateCaptor.capture());

        Certificate savedCertificate = certificateCaptor.getValue();

        assertThat(savedCertificate.getStudent()).isEqualTo(student);
        assertThat(savedCertificate.getCourse()).isEqualTo(course);
        assertThat(savedCertificate.getCertificateCode())
                .startsWith("CERT-")
                .hasSize(21);
        assertThat(savedCertificate.getIssuedAt()).isNotNull();
    }

    @Test
    void issueCertificateIfCourseCompleted_shouldNotCreateCertificate_whenLessonsAreNotCompleted() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(certificateRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(5L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(4L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(2L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(2L);

        // act
        certificateService.issueCertificateIfCourseCompleted(student, course);

        // assert
        verify(certificateRepository, never()).save(any());
    }

    @Test
    void issueCertificateIfCourseCompleted_shouldNotCreateCertificate_whenQuizzesAreNotPassed() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(certificateRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(5L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(5L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(2L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(1L);

        // act
        certificateService.issueCertificateIfCourseCompleted(student, course);

        // assert
        verify(certificateRepository, never()).save(any());
    }

    @Test
    void issueCertificateIfCourseCompleted_shouldNotCreateCertificate_whenCourseHasNoLessons() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        when(certificateRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        when(lessonRepository.countBySectionCourseId(courseId))
                .thenReturn(0L);

        when(lessonCompletionRepository.countByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(0L);

        when(quizRepository.countBySectionCourseId(courseId))
                .thenReturn(0L);

        when(quizSubmissionRepository.countPassedQuizzesByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(0L);

        // act
        certificateService.issueCertificateIfCourseCompleted(student, course);

        // assert
        verify(certificateRepository, never()).save(any());
    }

    @Test
    void getMyCertificates_shouldReturnCertificates_whenCurrentUserIsStudent() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long certificateId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Certificate certificate = TestDataFactory.certificate(certificateId, student, course);

        CertificateResponse certificateResponse = new CertificateResponse();
        certificateResponse.setId(certificateId);
        certificateResponse.setStudentId(studentId);
        certificateResponse.setStudentName(student.getFullName());
        certificateResponse.setCourseId(courseId);
        certificateResponse.setCourseTitle(course.getTitle());
        certificateResponse.setCertificateCode(certificate.getCertificateCode());
        certificateResponse.setIssuedAt(certificate.getIssuedAt());

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(certificateRepository.findByStudentIdOrderByIssuedAtDesc(studentId))
                .thenReturn(List.of(certificate));

        when(certificateMapper.toResponse(certificate))
                .thenReturn(certificateResponse);

        // act
        List<CertificateResponse> result =
                certificateService.getMyCertificates(currentUser);

        // assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(certificateId);
        assertThat(result.get(0).getStudentId()).isEqualTo(studentId);
        assertThat(result.get(0).getCourseId()).isEqualTo(courseId);
        assertThat(result.get(0).getCertificateCode()).isEqualTo(certificate.getCertificateCode());

        verify(certificateRepository).findByStudentIdOrderByIssuedAtDesc(studentId);
    }

    @Test
    void getMyCertificates_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() ->
                certificateService.getMyCertificates(currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can view certificates");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(certificateRepository);
    }

    @Test
    void getMyCertificates_shouldThrowResourceNotFound_whenStudentDoesNotExist() {
        // arrange
        Long studentId = 1L;
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(studentId, Role.STUDENT);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                certificateService.getMyCertificates(currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student not found");

        verifyNoInteractions(certificateRepository);
    }

    @Test
    void getMyCourseCertificate_shouldReturnCertificate_whenCourseIsPublishedAndStudentIsEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long certificateId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Certificate certificate = TestDataFactory.certificate(certificateId, student, course);

        CertificateResponse certificateResponse = new CertificateResponse();
        certificateResponse.setId(certificateId);
        certificateResponse.setStudentId(studentId);
        certificateResponse.setCourseId(courseId);
        certificateResponse.setCertificateCode(certificate.getCertificateCode());

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(certificateRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(certificate));

        when(certificateMapper.toResponse(certificate))
                .thenReturn(certificateResponse);

        // act
        CertificateResponse result =
                certificateService.getMyCourseCertificate(courseId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(certificateId);
        assertThat(result.getStudentId()).isEqualTo(studentId);
        assertThat(result.getCourseId()).isEqualTo(courseId);

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        verify(certificateMapper).toResponse(certificate);
    }

    @Test
    void getMyCourseCertificate_shouldReturnCertificate_whenCourseIsArchivedAndStudentIsEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long certificateId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        Certificate certificate = TestDataFactory.certificate(certificateId, student, course);

        CertificateResponse certificateResponse = new CertificateResponse();
        certificateResponse.setId(certificateId);
        certificateResponse.setStudentId(studentId);
        certificateResponse.setCourseId(courseId);
        certificateResponse.setCertificateCode(certificate.getCertificateCode());

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(certificateRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.of(certificate));

        when(certificateMapper.toResponse(certificate))
                .thenReturn(certificateResponse);

        // act
        CertificateResponse result =
                certificateService.getMyCourseCertificate(courseId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(certificateId);
        assertThat(result.getCourseId()).isEqualTo(courseId);

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        verify(certificateMapper).toResponse(certificate);
    }

    @Test
    void getMyCourseCertificate_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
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
                certificateService.getMyCourseCertificate(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must enroll in the course to view its certificate");

        verify(certificateRepository, never()).findByStudentIdAndCourseId(any(), any());
    }

    @Test
    void getMyCourseCertificate_shouldThrowBadRequest_whenCourseIsDraft() {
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
                certificateService.getMyCourseCertificate(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This course is temporarily under review and certificate is not available right now");

        verify(certificateRepository, never()).findByStudentIdAndCourseId(any(), any());
    }

    @Test
    void getMyCourseCertificate_shouldThrowResourceNotFound_whenCertificateDoesNotExist() {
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
                .thenReturn(true);

        when(certificateRepository.findByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                certificateService.getMyCourseCertificate(courseId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Certificate not found for this course");
    }

    @Test
    void downloadMyCertificatePdf_shouldReturnPdfBytes_whenCertificateBelongsToStudentAndCourseIsPublished() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long certificateId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Certificate certificate = TestDataFactory.certificate(certificateId, student, course);

        byte[] pdfBytes = "pdf-content".getBytes();

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(certificateRepository.findByIdAndStudentId(certificateId, studentId))
                .thenReturn(Optional.of(certificate));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(certificatePdfService.generateCertificatePdf(certificate))
                .thenReturn(pdfBytes);

        // act
        byte[] result =
                certificateService.downloadMyCertificatePdf(certificateId, currentUser);

        // assert
        assertThat(result).isEqualTo(pdfBytes);

        verify(certificatePdfService).generateCertificatePdf(certificate);
    }

    @Test
    void downloadMyCertificatePdf_shouldReturnPdfBytes_whenCourseIsArchivedAndStudentIsEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long certificateId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        Certificate certificate = TestDataFactory.certificate(certificateId, student, course);

        byte[] pdfBytes = "pdf-content".getBytes();

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(certificateRepository.findByIdAndStudentId(certificateId, studentId))
                .thenReturn(Optional.of(certificate));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(certificatePdfService.generateCertificatePdf(certificate))
                .thenReturn(pdfBytes);

        // act
        byte[] result =
                certificateService.downloadMyCertificatePdf(certificateId, currentUser);

        // assert
        assertThat(result).isEqualTo(pdfBytes);

        verify(certificatePdfService).generateCertificatePdf(certificate);
    }

    @Test
    void downloadMyCertificatePdf_shouldThrowResourceNotFound_whenCertificateDoesNotBelongToStudent() {
        // arrange
        Long studentId = 1L;
        Long certificateId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(certificateRepository.findByIdAndStudentId(certificateId, studentId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                certificateService.downloadMyCertificatePdf(certificateId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Certificate not found");

        verifyNoInteractions(certificatePdfService);
    }

    @Test
    void downloadMyCertificatePdf_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long certificateId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Certificate certificate = TestDataFactory.certificate(certificateId, student, course);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(certificateRepository.findByIdAndStudentId(certificateId, studentId))
                .thenReturn(Optional.of(certificate));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                certificateService.downloadMyCertificatePdf(certificateId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must enroll in the course to view its certificate");

        verifyNoInteractions(certificatePdfService);
    }
}