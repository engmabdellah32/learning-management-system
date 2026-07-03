package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.MessageResponse;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.DuplicateResourceException;
import com.global.lms.mapper.CourseMapper;
import com.global.lms.mapper.EnrollmentMapper;
import com.global.lms.repository.CourseRepository;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.UserRepository;
import com.global.lms.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import com.global.lms.dto.CourseResponse;
import com.global.lms.dto.EnrolledCourseResponse;
import com.global.lms.dto.PagedResponse;
import com.global.lms.entity.Enrollment;
import com.global.lms.exception.ResourceNotFoundException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private EnrollmentMapper enrollmentMapper;

    @Mock
    private CourseProgressService courseProgressService;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void enrollInCourse_shouldEnrollStudent_whenCourseIsPublished() {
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

        // act
        MessageResponse response = enrollmentService.enrollInCourse(courseId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("You have enrolled successfully in the course");

        verify(enrollmentRepository).save(any());
        verify(courseProgressService).createInitialProgress(student, course);
    }

    @Test
    void enrollInCourse_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() -> enrollmentService.enrollInCourse(10L, currentUser))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can perform this action");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(courseRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(courseProgressService);
    }

    @Test
    void enrollInCourse_shouldThrowBadRequest_whenCourseIsDraft() {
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

        // act + assert
        assertThatThrownBy(() -> enrollmentService.enrollInCourse(courseId, currentUser))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Enrollment is allowed only for published courses");

        verify(enrollmentRepository, never()).save(any());
        verifyNoInteractions(courseProgressService);
    }

    @Test
    void enrollInCourse_shouldThrowBadRequest_whenCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        // act + assert
        assertThatThrownBy(() -> enrollmentService.enrollInCourse(courseId, currentUser))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Enrollment is allowed only for published courses");

        verify(enrollmentRepository, never()).save(any());
        verifyNoInteractions(courseProgressService);
    }

    @Test
    void enrollInCourse_shouldThrowBadRequest_whenInstructorIsInactive() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        instructor.setActive(false);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        // act + assert
        assertThatThrownBy(() -> enrollmentService.enrollInCourse(courseId, currentUser))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Cannot enroll in a course with an inactive instructor");

        verify(enrollmentRepository, never()).save(any());
        verifyNoInteractions(courseProgressService);
    }

    @Test
    void enrollInCourse_shouldThrowDuplicateResource_whenStudentAlreadyEnrolled() {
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

        // act + assert
        assertThatThrownBy(() -> enrollmentService.enrollInCourse(courseId, currentUser))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("You are already enrolled in this course");

        verify(enrollmentRepository, never()).save(any());
        verifyNoInteractions(courseProgressService);
    }

    @Test
    void getMyEnrolledCourses_shouldReturnPagedCourses_whenStudentIsValid() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        Enrollment enrollment = new Enrollment();
        enrollment.setId(100L);
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setEnrolledAt(LocalDateTime.now());

        CourseResponse courseResponse = new CourseResponse();
        courseResponse.setId(courseId);
        courseResponse.setTitle("Spring Boot Course");
        courseResponse.setStatus(CourseStatus.PUBLISHED);

        EnrolledCourseResponse enrolledCourseResponse = new EnrolledCourseResponse();
        enrolledCourseResponse.setEnrollmentId(100L);
        enrolledCourseResponse.setCourse(courseResponse);
        enrolledCourseResponse.setAccessible(true);
        enrolledCourseResponse.setAccessMessage(null);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        int page = 0;
        int size = 10;
        String search = "  spring  ";
        String sortBy = "title";
        String sortDir = "desc";

        PageRequest pageable =
                PageRequest.of(page, size, Sort.by("course.title").descending());

        PageImpl<Enrollment> enrollmentsPage =
                new PageImpl<>(List.of(enrollment), pageable, 1);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        when(enrollmentRepository.findStudentEnrollments(
                studentId,
                CourseStatus.PUBLISHED,
                "spring",
                pageable
        )).thenReturn(enrollmentsPage);

        when(courseMapper.toResponse(course))
                .thenReturn(courseResponse);

        when(enrollmentMapper.toEnrolledCourseResponse(
                enrollment,
                courseResponse,
                true,
                null
        )).thenReturn(enrolledCourseResponse);

        // act
        PagedResponse<EnrolledCourseResponse> result =
                enrollmentService.getMyEnrolledCourses(
                        currentUser,
                        CourseStatus.PUBLISHED,
                        page,
                        search,
                        size,
                        sortBy,
                        sortDir
                );

        // assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getEnrollmentId()).isEqualTo(100L);
        assertThat(result.getContent().get(0).isAccessible()).isTrue();
        assertThat(result.getContent().get(0).getAccessMessage()).isNull();

        assertThat(result.getPage()).isEqualTo(0);
        assertThat(result.getSize()).isEqualTo(10);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.isLast()).isTrue();

        verify(enrollmentRepository).findStudentEnrollments(
                studentId,
                CourseStatus.PUBLISHED,
                "spring",
                pageable
        );
    }

    @Test
    void getMyEnrolledCourses_shouldThrowAccessDenied_whenCurrentUserIsNotStudent() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() ->
                enrollmentService.getMyEnrolledCourses(
                        currentUser,
                        null,
                        0,
                        null,
                        10,
                        "enrolledAt",
                        "desc"
                )
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only students can perform this action");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void getMyEnrolledCourses_shouldThrowBadRequest_whenSortByIsInvalid() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.STUDENT);

        // act + assert
        assertThatThrownBy(() ->
                enrollmentService.getMyEnrolledCourses(
                        currentUser,
                        null,
                        0,
                        null,
                        10,
                        "invalidField",
                        "desc"
                )
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid sortBy value: invalidField");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void getMyEnrolledCourses_shouldThrowResourceNotFound_whenStudentDoesNotExist() {
        // arrange
        Long studentId = 1L;
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(studentId, Role.STUDENT);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                enrollmentService.getMyEnrolledCourses(
                        currentUser,
                        null,
                        0,
                        null,
                        10,
                        "enrolledAt",
                        "desc"
                )
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Student not found");

        verifyNoInteractions(enrollmentRepository);
    }


}