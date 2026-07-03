package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.*;
import com.global.lms.entity.*;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.CourseMapper;
import com.global.lms.mapper.LessonMapper;
import com.global.lms.repository.*;
import com.global.lms.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private LessonMapper lessonMapper;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private SectionRepository sectionRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private LessonCompletionRepository lessonCompletionRepository;

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ChoiceRepository choiceRepository;

    @Mock
    private ProgressionService progressionService;

    @InjectMocks
    private CourseService courseService;

    @Test
    void createCourse_shouldCreateCourse_whenCurrentUserIsInstructor() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        CreateCourseRequest request = new CreateCourseRequest();
        request.setTitle("  Spring Boot  ");
        request.setDescription("  Backend course  ");

        Course mappedCourse = new Course();
        mappedCourse.setTitle("Spring Boot");
        mappedCourse.setDescription("Backend course");

        Course savedCourse = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);

        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.DRAFT);

        when(userRepository.findByIdAndActiveTrue(instructorId))
                .thenReturn(Optional.of(instructor));

        when(courseMapper.toEntity(request))
                .thenReturn(mappedCourse);

        when(courseRepository.save(mappedCourse))
                .thenReturn(savedCourse);

        when(courseMapper.toResponse(savedCourse))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.createCourse(request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(courseId);
        assertThat(result.getStatus()).isEqualTo(CourseStatus.DRAFT);

        assertThat(mappedCourse.getInstructor()).isEqualTo(instructor);
        assertThat(mappedCourse.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(mappedCourse.getCreatedAt()).isNotNull();
        assertThat(mappedCourse.getUpdatedAt()).isNotNull();

        verify(courseRepository).save(mappedCourse);
    }

    @Test
    void createCourse_shouldCreateCourseForAssignedInstructor_whenCurrentUserIsAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        CreateCourseRequest request = new CreateCourseRequest();
        request.setTitle("Spring Boot");
        request.setDescription("Backend course");
        request.setInstructorId(instructorId);

        Course mappedCourse = new Course();
        Course savedCourse = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.DRAFT);

        when(userRepository.findByIdAndActiveTrue(instructorId))
                .thenReturn(Optional.of(instructor));

        when(courseMapper.toEntity(request))
                .thenReturn(mappedCourse);

        when(courseRepository.save(mappedCourse))
                .thenReturn(savedCourse);

        when(courseMapper.toResponse(savedCourse))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.createCourse(request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(courseId);
        assertThat(mappedCourse.getInstructor()).isEqualTo(instructor);
        assertThat(mappedCourse.getStatus()).isEqualTo(CourseStatus.DRAFT);
    }

    @Test
    void createCourse_shouldThrowBadRequest_whenAdminDoesNotProvideInstructorId() {
        // arrange
        User admin = TestDataFactory.user(1L, Role.ADMIN);
        CustomUserDetails currentUser = new CustomUserDetails(admin);

        CreateCourseRequest request = new CreateCourseRequest();
        request.setTitle("Spring Boot");
        request.setDescription("Backend course");

        // act + assert
        assertThatThrownBy(() ->
                courseService.createCourse(request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Instructor id is required when admin creates a course");

        verifyNoInteractions(courseRepository);
    }

    @Test
    void createCourse_shouldThrowBadRequest_whenAssignedUserIsNotInstructor() {
        // arrange
        Long studentId = 3L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User student = TestDataFactory.user(studentId, Role.STUDENT);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        CreateCourseRequest request = new CreateCourseRequest();
        request.setTitle("Spring Boot");
        request.setDescription("Backend course");
        request.setInstructorId(studentId);

        when(userRepository.findByIdAndActiveTrue(studentId))
                .thenReturn(Optional.of(student));

        // act + assert
        assertThatThrownBy(() ->
                courseService.createCourse(request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Assigned user must have INSTRUCTOR role");

        verifyNoInteractions(courseRepository);
    }

    @Test
    void createCourse_shouldThrowAccessDenied_whenCurrentUserIsStudent() {
        // arrange
        User student = TestDataFactory.user(1L, Role.STUDENT);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        CreateCourseRequest request = new CreateCourseRequest();
        request.setTitle("Spring Boot");

        // act + assert
        assertThatThrownBy(() ->
                courseService.createCourse(request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to create courses");

        verifyNoInteractions(courseRepository);
    }

    @Test
    void findAllCourses_shouldThrowBadRequest_whenSortByIsInvalid() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.ADMIN);

        // act + assert
        assertThatThrownBy(() ->
                courseService.findAllCourses(
                        currentUser,
                        null,
                        0,
                        null,
                        10,
                        "invalid",
                        "desc"
                )
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid sortBy value: invalid");

        verifyNoInteractions(courseRepository);
    }

    @Test
    void findAllCourses_shouldThrowAccessDenied_whenStudentRequestsNonPublishedStatus() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.STUDENT);

        // act + assert
        assertThatThrownBy(() ->
                courseService.findAllCourses(
                        currentUser,
                        CourseStatus.DRAFT,
                        0,
                        null,
                        10,
                        "createdAt",
                        "desc"
                )
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Students can only view published courses");

        verifyNoInteractions(courseRepository);
    }

    @Test
    void findAllCourses_shouldReturnPagedCoursesForAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.PUBLISHED);

        PageRequest pageable = PageRequest.of(0, 10, org.springframework.data.domain.Sort.by("createdAt").descending());
        PageImpl<Course> page = new PageImpl<>(List.of(course), pageable, 1);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(page);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        PagedResponse<CourseResponse> result =
                courseService.findAllCourses(
                        currentUser,
                        CourseStatus.PUBLISHED,
                        0,
                        " spring ",
                        10,
                        "createdAt",
                        "desc"
                );

        // assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(courseId);
        assertThat(result.getPage()).isEqualTo(0);
        assertThat(result.getSize()).isEqualTo(10);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.isLast()).isTrue();
    }

    @Test
    void getMyInstructingCourses_shouldReturnInstructorCourses() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.DRAFT);

        PageRequest pageable = PageRequest.of(0, 10, org.springframework.data.domain.Sort.by("title").ascending());
        PageImpl<Course> page = new PageImpl<>(List.of(course), pageable, 1);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(userRepository.findByIdAndActiveTrue(instructorId))
                .thenReturn(Optional.of(instructor));

        when(courseRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(page);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        PagedResponse<CourseResponse> result =
                courseService.getMyInstructingCourses(
                        currentUser,
                        CourseStatus.DRAFT,
                        0,
                        "spring",
                        10,
                        "title",
                        "asc"
                );

        // assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(courseId);
    }

    @Test
    void getMyInstructingCourses_shouldThrowResourceNotFound_whenInstructorDoesNotExist() {
        // arrange
        Long instructorId = 2L;
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(instructorId, Role.INSTRUCTOR);

        when(userRepository.findByIdAndActiveTrue(instructorId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                courseService.getMyInstructingCourses(
                        currentUser,
                        null,
                        0,
                        null,
                        10,
                        "createdAt",
                        "desc"
                )
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Instructor not found");

        verifyNoInteractions(courseRepository);
    }

    @Test
    void findCourseById_shouldReturnCourse_whenStudentViewsPublishedCourse() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.PUBLISHED);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.findCourseById(courseId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(courseId);
        assertThat(result.getStatus()).isEqualTo(CourseStatus.PUBLISHED);

        verify(enrollmentRepository, never()).existsByStudentIdAndCourseId(any(), any());
    }

    @Test
    void findCourseById_shouldReturnCourse_whenStudentIsEnrolledAndCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.ARCHIVED);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.findCourseById(courseId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(courseId);
        assertThat(result.getStatus()).isEqualTo(CourseStatus.ARCHIVED);

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
    }

    @Test
    void findCourseById_shouldThrowAccessDenied_whenStudentViewsArchivedCourseWithoutEnrollment() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                courseService.findCourseById(courseId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view this course");

        verify(courseMapper, never()).toResponse(any());
    }

    @Test
    void findCourseById_shouldReturnCourse_whenInstructorOwnsDraftCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.DRAFT);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.findCourseById(courseId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(courseId);
    }

    @Test
    void findCourseById_shouldThrowResourceNotFound_whenCourseDoesNotExist() {
        // arrange
        Long courseId = 10L;
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(1L, Role.ADMIN);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.empty());

        // act + assert
        assertThatThrownBy(() ->
                courseService.findCourseById(courseId, currentUser)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Course not found");
    }

    @Test
    void updateCourse_shouldUpdateCourseAndMovePublishedCourseToDraft_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        course.setTitle("Old title");
        course.setDescription("Old description");

        UpdateCourseRequest request = new UpdateCourseRequest();
        request.setTitle("  New title  ");
        request.setDescription("  New description  ");

        CourseResponse response = courseResponse(courseId, "New title", CourseStatus.DRAFT);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(courseRepository.save(course))
                .thenReturn(course);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.updateCourse(courseId, request, currentUser);

        // assert
        assertThat(result.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getTitle()).isEqualTo("New title");
        assertThat(course.getDescription()).isEqualTo("New description");
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getUpdatedAt()).isNotNull();

        verify(courseRepository).save(course);
    }

    @Test
    void updateCourse_shouldUpdateCourseWithoutChangingStatus_whenAdminUpdatesPublishedCourse() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        course.setTitle("Old title");

        UpdateCourseRequest request = new UpdateCourseRequest();
        request.setTitle("New title");

        CourseResponse response = courseResponse(courseId, "New title", CourseStatus.PUBLISHED);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(courseRepository.save(course))
                .thenReturn(course);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.updateCourse(courseId, request, currentUser);

        // assert
        assertThat(result.getStatus()).isEqualTo(CourseStatus.PUBLISHED);
        assertThat(course.getStatus()).isEqualTo(CourseStatus.PUBLISHED);
        assertThat(course.getTitle()).isEqualTo("New title");
    }

    @Test
    void updateCourse_shouldThrowBadRequest_whenNoChangesDetected() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        course.setTitle("Same title");

        UpdateCourseRequest request = new UpdateCourseRequest();
        request.setTitle("Same title");

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        // act + assert
        assertThatThrownBy(() ->
                courseService.updateCourse(courseId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("No changes detected");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void updateCourse_shouldThrowAccessDenied_whenInstructorDoesNotOwnCourse() {
        // arrange
        Long ownerId = 2L;
        Long otherInstructorId = 3L;
        Long courseId = 10L;

        User owner = TestDataFactory.user(ownerId, Role.INSTRUCTOR);
        User otherInstructor = TestDataFactory.user(otherInstructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, owner);

        UpdateCourseRequest request = new UpdateCourseRequest();
        request.setTitle("New title");

        CustomUserDetails currentUser = new CustomUserDetails(otherInstructor);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        // act + assert
        assertThatThrownBy(() ->
                courseService.updateCourse(courseId, request, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to update this course");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void draftCourse_shouldMoveCourseToDraft_whenCurrentUserIsAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.DRAFT);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(courseRepository.save(course))
                .thenReturn(course);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.draftCourse(courseId, currentUser);

        // assert
        assertThat(result.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void draftCourse_shouldThrowAccessDenied_whenCurrentUserIsNotAdmin() {
        // arrange
        CustomUserDetails currentUser =
                TestDataFactory.currentUser(2L, Role.INSTRUCTOR);

        // act + assert
        assertThatThrownBy(() ->
                courseService.draftCourse(10L, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Only admin can perform this action");

        verifyNoInteractions(courseRepository);
    }

    @Test
    void publishCourse_shouldPublishCourse_whenCourseIsValidDraft() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long questionId = 2000L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);
        Question question = TestDataFactory.question(questionId, quiz, 1);

        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.PUBLISHED);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(lessonRepository.existsBySectionId(sectionId))
                .thenReturn(true);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.countByQuizId(quizId))
                .thenReturn(1L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(question));

        when(choiceRepository.countByQuestionId(questionId))
                .thenReturn(2L);

        when(choiceRepository.countByQuestionIdAndCorrectTrue(questionId))
                .thenReturn(1L);

        when(courseRepository.save(course))
                .thenReturn(course);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.publishCourse(courseId, currentUser);

        // assert
        assertThat(result.getStatus()).isEqualTo(CourseStatus.PUBLISHED);
        assertThat(course.getStatus()).isEqualTo(CourseStatus.PUBLISHED);
        assertThat(course.getUpdatedAt()).isNotNull();

        verify(courseRepository).save(course);
    }

    @Test
    void publishCourse_shouldThrowBadRequest_whenCourseIsNotDraft() {
        // arrange
        Long courseId = 10L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        // act + assert
        assertThatThrownBy(() ->
                courseService.publishCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Only draft courses can be published");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void publishCourse_shouldThrowBadRequest_whenCourseHasNoSections() {
        // arrange
        Long courseId = 10L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of());

        // act + assert
        assertThatThrownBy(() ->
                courseService.publishCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Course must have at least one section before publishing");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void publishCourse_shouldThrowBadRequest_whenSectionHasNoLessons() {
        // arrange
        Long courseId = 10L;
        Long sectionId = 100L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        section.setTitle("Introduction");

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(lessonRepository.existsBySectionId(sectionId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                courseService.publishCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Section 'Introduction' must have at least one lesson before publishing");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void publishCourse_shouldThrowBadRequest_whenQuizHasNoQuestions() {
        // arrange
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);
        quiz.setTitle("Final Quiz");

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(lessonRepository.existsBySectionId(sectionId))
                .thenReturn(true);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.countByQuizId(quizId))
                .thenReturn(0L);

        // act + assert
        assertThatThrownBy(() ->
                courseService.publishCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Quiz 'Final Quiz' must have at least one question before publishing");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void publishCourse_shouldThrowBadRequest_whenQuestionHasLessThanTwoChoices() {
        // arrange
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long questionId = 2000L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);
        Question question = TestDataFactory.question(questionId, quiz, 1);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(lessonRepository.existsBySectionId(sectionId))
                .thenReturn(true);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.countByQuizId(quizId))
                .thenReturn(1L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(question));

        when(choiceRepository.countByQuestionId(questionId))
                .thenReturn(1L);

        // act + assert
        assertThatThrownBy(() ->
                courseService.publishCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Question with id 2000 must have at least 2 choices before publishing");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void publishCourse_shouldThrowBadRequest_whenQuestionDoesNotHaveExactlyOneCorrectChoice() {
        // arrange
        Long courseId = 10L;
        Long sectionId = 100L;
        Long quizId = 1000L;
        Long questionId = 2000L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Quiz quiz = TestDataFactory.quiz(quizId, section);
        Question question = TestDataFactory.question(questionId, quiz, 1);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(lessonRepository.existsBySectionId(sectionId))
                .thenReturn(true);

        when(quizRepository.findBySectionId(sectionId))
                .thenReturn(Optional.of(quiz));

        when(questionRepository.countByQuizId(quizId))
                .thenReturn(1L);

        when(questionRepository.findByQuizIdOrderByOrderIndexAsc(quizId))
                .thenReturn(List.of(question));

        when(choiceRepository.countByQuestionId(questionId))
                .thenReturn(2L);

        when(choiceRepository.countByQuestionIdAndCorrectTrue(questionId))
                .thenReturn(2L);

        // act + assert
        assertThatThrownBy(() ->
                courseService.publishCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Question with id 2000 must have exactly one correct choice before publishing");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void deleteCourse_shouldDeleteDraftCourse_whenAdminAndNoEnrollments() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByCourseId(courseId))
                .thenReturn(false);

        // act
        MessageResponse response =
                courseService.deleteCourse(courseId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Course with id: 10 has been deleted successfully");

        verify(courseRepository).delete(course);
    }

    @Test
    void deleteCourse_shouldThrowBadRequest_whenCourseIsNotDraft() {
        // arrange
        Long courseId = 10L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        // act + assert
        assertThatThrownBy(() ->
                courseService.deleteCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Only draft courses can be deleted");

        verify(courseRepository, never()).delete(any(Course.class));    }

    @Test
    void deleteCourse_shouldThrowBadRequest_whenCourseHasEnrollments() {
        // arrange
        Long courseId = 10L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByCourseId(courseId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                courseService.deleteCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Course cannot be deleted because it has enrollments");

        verify(courseRepository, never()).delete(any(Course.class));
    }

    @Test
    void archiveCourse_shouldArchiveCourse_whenCurrentUserIsAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.ARCHIVED);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(courseRepository.save(course))
                .thenReturn(course);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.archiveCourse(courseId, currentUser);

        // assert
        assertThat(result.getStatus()).isEqualTo(CourseStatus.ARCHIVED);
        assertThat(course.getStatus()).isEqualTo(CourseStatus.ARCHIVED);
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void archiveCourse_shouldThrowBadRequest_whenCourseAlreadyArchived() {
        // arrange
        Long courseId = 10L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        // act + assert
        assertThatThrownBy(() ->
                courseService.archiveCourse(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Course is already archived");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void restoreCourseToDraft_shouldRestoreArchivedCourseToDraft_whenCurrentUserIsAdmin() {
        // arrange
        Long adminId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User admin = TestDataFactory.user(adminId, Role.ADMIN);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        CourseResponse response = courseResponse(courseId, "Spring Boot", CourseStatus.DRAFT);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(courseRepository.save(course))
                .thenReturn(course);

        when(courseMapper.toResponse(course))
                .thenReturn(response);

        // act
        CourseResponse result =
                courseService.restoreCourseToDraft(courseId, currentUser);

        // assert
        assertThat(result.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void restoreCourseToDraft_shouldThrowBadRequest_whenCourseIsNotArchived() {
        // arrange
        Long courseId = 10L;

        User admin = TestDataFactory.user(1L, Role.ADMIN);
        User instructor = TestDataFactory.user(2L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        CustomUserDetails currentUser = new CustomUserDetails(admin);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        // act + assert
        assertThatThrownBy(() ->
                courseService.restoreCourseToDraft(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Only archived courses can be restored to draft");

        verify(courseRepository, never()).save(any());
    }

    @Test
    void getCourseContent_shouldReturnContentForEnrolledStudent_whenCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lesson1Id = 1000L;
        Long lesson2Id = 1001L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        Lesson lesson1 = TestDataFactory.lesson(lesson1Id, section);
        lesson1.setOrderIndex(1);

        Lesson lesson2 = TestDataFactory.lesson(lesson2Id, section);
        lesson2.setOrderIndex(2);

        LocalDateTime completedAt = LocalDateTime.now();

        LessonCompletion completion = new LessonCompletion();
        completion.setStudent(student);
        completion.setLesson(lesson1);
        completion.setCompletedAt(completedAt);

        LessonResponse lesson1Response = lessonResponse(lesson1Id, "Lesson 1000", sectionId, courseId);
        LessonResponse lesson2Response = lessonResponse(lesson2Id, "Lesson 1001", sectionId, courseId);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(lessonRepository.findBySectionCourseId(courseId))
                .thenReturn(List.of(lesson2, lesson1));

        when(lessonCompletionRepository.findByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(List.of(completion));

        when(progressionService.isSectionLockedForStudent(section, studentId))
                .thenReturn(false);

        when(lessonMapper.toResponse(lesson1))
                .thenReturn(lesson1Response);

        when(lessonMapper.toResponse(lesson2))
                .thenReturn(lesson2Response);

        // act
        CourseContentResponse result =
                courseService.getCourseContent(courseId, currentUser);

        // assert
        assertThat(result.getCourseId()).isEqualTo(courseId);
        assertThat(result.getCourseTitle()).isEqualTo(course.getTitle());
        assertThat(result.getNextLessonId()).isEqualTo(lesson2Id);

        assertThat(result.getSections()).hasSize(1);
        assertThat(result.getSections().get(0).getId()).isEqualTo(sectionId);
        assertThat(result.getSections().get(0).getLessons()).hasSize(2);

        LessonResponse firstLesson = result.getSections().get(0).getLessons().get(0);
        LessonResponse secondLesson = result.getSections().get(0).getLessons().get(1);

        assertThat(firstLesson.getId()).isEqualTo(lesson1Id);
        assertThat(firstLesson.getCompleted()).isTrue();
        assertThat(firstLesson.getCompletedAt()).isEqualTo(completedAt);
        assertThat(firstLesson.getLocked()).isFalse();

        assertThat(secondLesson.getId()).isEqualTo(lesson2Id);
        assertThat(secondLesson.getCompleted()).isFalse();
        assertThat(secondLesson.getCompletedAt()).isNull();
        assertThat(secondLesson.getLocked()).isFalse();
    }

    @Test
    void getCourseContent_shouldHideLessonContent_whenStudentSectionIsLocked() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        LessonResponse lessonResponse = lessonResponse(lessonId, "Lesson 1000", sectionId, courseId);
        lessonResponse.setTextContent("Hidden content");
        lessonResponse.setVideoUrl("hidden-video");
        lessonResponse.setPdfUrl("hidden-pdf");

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(lessonRepository.findBySectionCourseId(courseId))
                .thenReturn(List.of(lesson));

        when(lessonCompletionRepository.findByStudentIdAndLessonSectionCourseId(studentId, courseId))
                .thenReturn(List.of());

        when(progressionService.isSectionLockedForStudent(section, studentId))
                .thenReturn(true);

        when(lessonMapper.toResponse(lesson))
                .thenReturn(lessonResponse);

        // act
        CourseContentResponse result =
                courseService.getCourseContent(courseId, currentUser);

        // assert
        LessonResponse returnedLesson =
                result.getSections().get(0).getLessons().get(0);

        assertThat(returnedLesson.getLocked()).isTrue();
        assertThat(returnedLesson.getLockReason())
                .isEqualTo(ProgressionService.PREVIOUS_SECTION_QUIZ_REQUIRED_MESSAGE);

        assertThat(returnedLesson.getTextContent()).isNull();
        assertThat(returnedLesson.getVideoUrl()).isNull();
        assertThat(returnedLesson.getPdfUrl()).isNull();
    }

    @Test
    void getCourseContent_shouldReturnContentForInstructorOwner() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        LessonResponse lessonResponse = lessonResponse(lessonId, "Lesson 1000", sectionId, courseId);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(lessonRepository.findBySectionCourseId(courseId))
                .thenReturn(List.of(lesson));

        when(lessonMapper.toResponse(lesson))
                .thenReturn(lessonResponse);

        // act
        CourseContentResponse result =
                courseService.getCourseContent(courseId, currentUser);

        // assert
        assertThat(result.getCourseId()).isEqualTo(courseId);
        assertThat(result.getNextLessonId()).isNull();

        LessonResponse returnedLesson =
                result.getSections().get(0).getLessons().get(0);

        assertThat(returnedLesson.getCompleted()).isNull();
        assertThat(returnedLesson.getCompletedAt()).isNull();
        assertThat(returnedLesson.getLocked()).isNull();
        assertThat(returnedLesson.getLockReason()).isNull();

        verifyNoInteractions(lessonCompletionRepository);
        verifyNoInteractions(progressionService);
    }

    @Test
    void getCourseContent_shouldThrowBadRequest_whenStudentIsNotEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                courseService.getCourseContent(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("You must enroll in the course to access its content");

        verifyNoInteractions(sectionRepository);
        verifyNoInteractions(lessonRepository);
    }

    @Test
    void getCourseContent_shouldThrowBadRequest_whenStudentAccessesDraftCourse() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                courseService.getCourseContent(courseId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This course is temporarily under review and will be available again soon.");

        verifyNoInteractions(sectionRepository);
        verifyNoInteractions(lessonRepository);
    }

    private CourseResponse courseResponse(Long id, String title, CourseStatus status) {
        CourseResponse response = new CourseResponse();
        response.setId(id);
        response.setTitle(title);
        response.setDescription("Course description");
        response.setStatus(status);
        return response;
    }

    private LessonResponse lessonResponse(Long id, String title, Long sectionId, Long courseId) {
        LessonResponse response = new LessonResponse();
        response.setId(id);
        response.setTitle(title);
        response.setSectionId(sectionId);
        response.setCourseId(courseId);
        response.setTextContent("Lesson content");
        return response;
    }
}