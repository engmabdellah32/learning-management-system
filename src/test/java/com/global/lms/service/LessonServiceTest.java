package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.LessonResponse;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Lesson;
import com.global.lms.entity.LessonContentType;
import com.global.lms.entity.Role;
import com.global.lms.entity.Section;
import com.global.lms.entity.User;
import com.global.lms.mapper.LessonMapper;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.LessonCompletionRepository;
import com.global.lms.repository.LessonRepository;
import com.global.lms.repository.SectionRepository;
import com.global.lms.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import com.global.lms.dto.CreateLessonRequest;
import com.global.lms.dto.UpdateLessonRequest;
import com.global.lms.dto.ReorderLessonsRequest;
import com.global.lms.dto.MessageResponse;
import com.global.lms.entity.LessonCompletion;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LessonServiceTest {

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private SectionRepository sectionRepository;

    @Mock
    private LessonMapper lessonMapper;

    @Mock
    private LessonCompletionRepository lessonCompletionRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private ProgressionService progressionService;

    @Mock
    private CourseWorkflowService courseWorkflowService;

    @InjectMocks
    private LessonService lessonService;

    @Test
    void getLessonsBySectionId_shouldAllowStudent_whenCourseIsPublished() {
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

        CustomUserDetails currentUser = new CustomUserDetails(student);

        LessonResponse lessonResponse = new LessonResponse();
        lessonResponse.setId(lessonId);
        lessonResponse.setTitle("Lesson 1000");
        lessonResponse.setOrderIndex(1);
        lessonResponse.setContentType(LessonContentType.TEXT);
        lessonResponse.setTextContent("Lesson content");
        lessonResponse.setSectionId(sectionId);
        lessonResponse.setCourseId(courseId);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(lessonRepository.findBySectionIdOrderByOrderIndexAsc(sectionId))
                .thenReturn(List.of(lesson));

        when(lessonCompletionRepository.findByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(List.of());

        when(progressionService.isSectionLockedForStudent(section, studentId))
                .thenReturn(false);

        when(lessonMapper.toResponse(lesson))
                .thenReturn(lessonResponse);

        // act
        List<LessonResponse> result =
                lessonService.getLessonsBySectionId(sectionId, currentUser);

        // assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(lessonId);
        assertThat(result.get(0).getSectionId()).isEqualTo(sectionId);
        assertThat(result.get(0).getCourseId()).isEqualTo(courseId);
        assertThat(result.get(0).getCompleted()).isFalse();
        assertThat(result.get(0).getLocked()).isFalse();

        verify(lessonRepository).findBySectionIdOrderByOrderIndexAsc(sectionId);
    }

    @Test
    void getLessonsBySectionId_shouldAllowEnrolledStudent_whenCourseIsArchived() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        LessonResponse lessonResponse = new LessonResponse();
        lessonResponse.setId(lessonId);
        lessonResponse.setTitle("Lesson 1000");
        lessonResponse.setOrderIndex(1);
        lessonResponse.setContentType(LessonContentType.TEXT);
        lessonResponse.setTextContent("Lesson content");
        lessonResponse.setSectionId(sectionId);
        lessonResponse.setCourseId(courseId);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(lessonRepository.findBySectionIdOrderByOrderIndexAsc(sectionId))
                .thenReturn(List.of(lesson));

        when(lessonCompletionRepository.findByStudentIdAndLessonSectionId(studentId, sectionId))
                .thenReturn(List.of());

        when(progressionService.isSectionLockedForStudent(section, studentId))
                .thenReturn(false);

        when(lessonMapper.toResponse(lesson))
                .thenReturn(lessonResponse);

        // act
        List<LessonResponse> result =
                lessonService.getLessonsBySectionId(sectionId, currentUser);

        // assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(lessonId);
        assertThat(result.get(0).getCompleted()).isFalse();
        assertThat(result.get(0).getLocked()).isFalse();

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        verify(lessonRepository).findBySectionIdOrderByOrderIndexAsc(sectionId);
    }

    @Test
    void getLessonsBySectionId_shouldDenyStudent_whenCourseIsArchivedAndStudentIsNotEnrolled() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.ARCHIVED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                lessonService.getLessonsBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view lessons of this course");

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        verify(lessonRepository, never()).findBySectionIdOrderByOrderIndexAsc(anyLong());
    }

    @Test
    void getLessonsBySectionId_shouldDenyStudent_whenCourseIsDraft() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        // act + assert
        assertThatThrownBy(() ->
                lessonService.getLessonsBySectionId(sectionId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view lessons of this course");

        verify(lessonRepository, never()).findBySectionIdOrderByOrderIndexAsc(anyLong());
    }

    @Test
    void getLessonsBySectionId_shouldAllowInstructor_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        LessonResponse lessonResponse = new LessonResponse();
        lessonResponse.setId(lessonId);
        lessonResponse.setTitle("Lesson 1000");
        lessonResponse.setOrderIndex(1);
        lessonResponse.setContentType(LessonContentType.TEXT);
        lessonResponse.setTextContent("Lesson content");
        lessonResponse.setSectionId(sectionId);
        lessonResponse.setCourseId(courseId);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(lessonRepository.findBySectionIdOrderByOrderIndexAsc(sectionId))
                .thenReturn(List.of(lesson));

        when(lessonMapper.toResponse(lesson))
                .thenReturn(lessonResponse);

        // act
        List<LessonResponse> result =
                lessonService.getLessonsBySectionId(sectionId, currentUser);

        // assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(lessonId);
        assertThat(result.get(0).getSectionId()).isEqualTo(sectionId);

        verify(lessonRepository).findBySectionIdOrderByOrderIndexAsc(sectionId);
    }

    @Test
    void getLessonById_shouldReturnCompletedAndLockedStateForStudent() {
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

        LocalDateTime completedAt = LocalDateTime.now();

        LessonCompletion completion = new LessonCompletion();
        completion.setStudent(student);
        completion.setLesson(lesson);
        completion.setCompletedAt(completedAt);

        LessonResponse lessonResponse = new LessonResponse();
        lessonResponse.setId(lessonId);
        lessonResponse.setTitle("Lesson 1000");
        lessonResponse.setTextContent("Secret content");
        lessonResponse.setSectionId(sectionId);
        lessonResponse.setCourseId(courseId);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(lessonMapper.toResponse(lesson))
                .thenReturn(lessonResponse);

        when(lessonCompletionRepository.findByStudentIdAndLessonId(studentId, lessonId))
                .thenReturn(Optional.of(completion));

        when(progressionService.isSectionLockedForStudent(section, studentId))
                .thenReturn(false);

        // act
        LessonResponse result =
                lessonService.getLessonById(lessonId, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(lessonId);
        assertThat(result.getCompleted()).isTrue();
        assertThat(result.getCompletedAt()).isEqualTo(completedAt);
        assertThat(result.getLocked()).isFalse();
        assertThat(result.getLockReason()).isNull();
    }

    @Test
    void getLessonById_shouldHideContent_whenSectionIsLockedForStudent() {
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

        LessonResponse lessonResponse = new LessonResponse();
        lessonResponse.setId(lessonId);
        lessonResponse.setTextContent("Hidden text");
        lessonResponse.setVideoUrl("video-url");
        lessonResponse.setPdfUrl("pdf-url");

        CustomUserDetails currentUser = new CustomUserDetails(student);

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(lessonMapper.toResponse(lesson))
                .thenReturn(lessonResponse);

        when(lessonCompletionRepository.findByStudentIdAndLessonId(studentId, lessonId))
                .thenReturn(Optional.empty());

        when(progressionService.isSectionLockedForStudent(section, studentId))
                .thenReturn(true);

        // act
        LessonResponse result =
                lessonService.getLessonById(lessonId, currentUser);

        // assert
        assertThat(result.getLocked()).isTrue();
        assertThat(result.getLockReason())
                .isEqualTo(progressionService.PREVIOUS_SECTION_QUIZ_REQUIRED_MESSAGE);

        assertThat(result.getTextContent()).isNull();
        assertThat(result.getVideoUrl()).isNull();
        assertThat(result.getPdfUrl()).isNull();
    }

    @Test
    void createLesson_shouldCreateTextLesson_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        Lesson lastLesson = TestDataFactory.lesson(999L, section);
        lastLesson.setOrderIndex(2);

        CreateLessonRequest request = new CreateLessonRequest();
        request.setTitle("  Intro lesson  ");
        request.setContentType(LessonContentType.TEXT);
        request.setTextContent("Lesson text");

        Lesson mappedLesson = new Lesson();

        Lesson savedLesson = TestDataFactory.lesson(lessonId, section);
        savedLesson.setTitle("Intro lesson");
        savedLesson.setOrderIndex(3);

        LessonResponse response = new LessonResponse();
        response.setId(lessonId);
        response.setTitle("Intro lesson");
        response.setOrderIndex(3);
        response.setSectionId(sectionId);
        response.setCourseId(courseId);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(lessonRepository.existsBySectionIdAndTitleIgnoreCase(sectionId, "Intro lesson"))
                .thenReturn(false);

        when(lessonMapper.toEntity(request))
                .thenReturn(mappedLesson);

        when(lessonRepository.findTopBySectionIdOrderByOrderIndexDesc(sectionId))
                .thenReturn(Optional.of(lastLesson));

        when(lessonRepository.save(mappedLesson))
                .thenReturn(savedLesson);

        when(lessonMapper.toResponse(savedLesson))
                .thenReturn(response);

        // act
        LessonResponse result =
                lessonService.createLesson(sectionId, request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(lessonId);
        assertThat(result.getTitle()).isEqualTo("Intro lesson");
        assertThat(result.getOrderIndex()).isEqualTo(3);

        assertThat(mappedLesson.getTitle()).isEqualTo("Intro lesson");
        assertThat(mappedLesson.getSection()).isEqualTo(section);
        assertThat(mappedLesson.getOrderIndex()).isEqualTo(3);

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
        verify(lessonRepository).save(mappedLesson);
    }

    @Test
    void createLesson_shouldThrowBadRequest_whenTextContentIsMissingForTextLesson() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CreateLessonRequest request = new CreateLessonRequest();
        request.setTitle("Intro");
        request.setContentType(LessonContentType.TEXT);
        request.setTextContent("   ");

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(lessonRepository.existsBySectionIdAndTitleIgnoreCase(sectionId, "Intro"))
                .thenReturn(false);

        // act + assert
        assertThatThrownBy(() ->
                lessonService.createLesson(sectionId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Text content is required for TEXT lessons");

        verify(lessonRepository, never()).save(any());
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void updateLesson_shouldUpdateTitleAndContent_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        Lesson lesson = TestDataFactory.lesson(lessonId, section);
        lesson.setTitle("Old title");
        lesson.setContentType(LessonContentType.TEXT);
        lesson.setTextContent("Old text");

        UpdateLessonRequest request = new UpdateLessonRequest();
        request.setTitle("  New title  ");
        request.setContentType(LessonContentType.VIDEO);
        request.setVideoUrl("  https://example.com/video  ");

        LessonResponse response = new LessonResponse();
        response.setId(lessonId);
        response.setTitle("New title");
        response.setContentType(LessonContentType.VIDEO);
        response.setVideoUrl("https://example.com/video");

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        when(lessonRepository.existsBySectionIdAndTitleIgnoreCaseAndIdNot(
                sectionId,
                "New title",
                lessonId
        )).thenReturn(false);

        when(lessonRepository.save(lesson))
                .thenReturn(lesson);

        when(lessonMapper.toResponse(lesson))
                .thenReturn(response);

        // act
        LessonResponse result =
                lessonService.updateLesson(lessonId, request, currentUser);

        // assert
        assertThat(result.getTitle()).isEqualTo("New title");
        assertThat(result.getContentType()).isEqualTo(LessonContentType.VIDEO);

        assertThat(lesson.getTitle()).isEqualTo("New title");
        assertThat(lesson.getContentType()).isEqualTo(LessonContentType.VIDEO);
        assertThat(lesson.getVideoUrl()).isEqualTo("https://example.com/video");
        assertThat(lesson.getTextContent()).isNull();
        assertThat(lesson.getPdfUrl()).isNull();

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
        verify(lessonRepository).save(lesson);
    }

    @Test
    void updateLesson_shouldThrowBadRequest_whenNoChangesDetected() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        Lesson lesson = TestDataFactory.lesson(lessonId, section);
        lesson.setTitle("Same title");
        lesson.setContentType(LessonContentType.TEXT);
        lesson.setTextContent("Same content");

        UpdateLessonRequest request = new UpdateLessonRequest();
        request.setTitle("Same title");

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        // act + assert
        assertThatThrownBy(() ->
                lessonService.updateLesson(lessonId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("No changes detected");

        verify(lessonRepository, never()).save(any());
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void deleteLesson_shouldDeleteLesson_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;
        Long lessonId = 1000L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        Lesson lesson = TestDataFactory.lesson(lessonId, section);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(lessonRepository.findById(lessonId))
                .thenReturn(Optional.of(lesson));

        // act
        MessageResponse response =
                lessonService.deleteLesson(lessonId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Lesson with id: 1000 has been deleted successfully");

        verify(lessonRepository).delete(lesson);
        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
    }

    @Test
    void reorderLessons_shouldReorderLessonsSuccessfully() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        Lesson lesson1 = TestDataFactory.lesson(1L, section);
        lesson1.setOrderIndex(1);

        Lesson lesson2 = TestDataFactory.lesson(2L, section);
        lesson2.setOrderIndex(2);

        ReorderLessonsRequest request = new ReorderLessonsRequest();
        request.setLessonIds(List.of(2L, 1L));

        LessonResponse response1 = new LessonResponse();
        response1.setId(1L);
        response1.setOrderIndex(2);

        LessonResponse response2 = new LessonResponse();
        response2.setId(2L);
        response2.setOrderIndex(1);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        List<Lesson> lessons = Arrays.asList(lesson1, lesson2);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(lessonRepository.findBySectionId(sectionId))
                .thenReturn(lessons);

        when(lessonRepository.saveAll(lessons))
                .thenReturn(lessons);

        when(lessonMapper.toResponse(lesson1))
                .thenReturn(response1);

        when(lessonMapper.toResponse(lesson2))
                .thenReturn(response2);

        // act
        List<LessonResponse> result =
                lessonService.reorderLessons(sectionId, request, currentUser);

        // assert
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(2L);
        assertThat(result.get(0).getOrderIndex()).isEqualTo(1);
        assertThat(result.get(1).getId()).isEqualTo(1L);
        assertThat(result.get(1).getOrderIndex()).isEqualTo(2);

        verify(lessonRepository).flush();
        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
    }

    @Test
    void reorderLessons_shouldThrowBadRequest_whenRequestHasIdsFromAnotherSection() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        Lesson lesson1 = TestDataFactory.lesson(1L, section);
        Lesson lesson2 = TestDataFactory.lesson(2L, section);

        ReorderLessonsRequest request = new ReorderLessonsRequest();
        request.setLessonIds(List.of(1L, 999L));

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(lessonRepository.findBySectionId(sectionId))
                .thenReturn(List.of(lesson1, lesson2));

        // act + assert
        assertThatThrownBy(() ->
                lessonService.reorderLessons(sectionId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Reorder request must contain only lesson ids belonging to this section");

        verify(lessonRepository, never()).saveAll(any());
        verify(lessonRepository, never()).flush();
    }


}