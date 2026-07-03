package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.dto.*;
import com.global.lms.entity.*;
import com.global.lms.exception.BadRequestException;
import com.global.lms.mapper.SectionMapper;
import com.global.lms.repository.CourseRepository;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.LessonRepository;
import com.global.lms.repository.SectionRepository;
import com.global.lms.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SectionServiceTest {

    @Mock
    private SectionRepository sectionRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private SectionMapper sectionMapper;

    @Mock
    private CourseWorkflowService courseWorkflowService;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @InjectMocks
    private SectionService sectionService;

    @Test
    void getSectionsByCourseId_shouldAllowStudent_whenCourseIsPublished() {
        // arrange
        Long studentId = 1L;
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User student = TestDataFactory.user(studentId, Role.STUDENT);
        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CustomUserDetails currentUser = new CustomUserDetails(student);

        SectionResponse sectionResponse = new SectionResponse();
        sectionResponse.setId(sectionId);
        sectionResponse.setTitle("Section 100");
        sectionResponse.setOrderIndex(1);
        sectionResponse.setCourseId(courseId);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(sectionMapper.toResponse(section))
                .thenReturn(sectionResponse);

        // act
        List<SectionResponse> result =
                sectionService.getSectionsByCourseId(courseId, currentUser);

        // assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(sectionId);
        assertThat(result.get(0).getCourseId()).isEqualTo(courseId);
        assertThat(result.get(0).getTitle()).isEqualTo("Section 100");

        verify(sectionRepository).findByCourseIdOrderByOrderIndexAsc(courseId);
    }

    @Test
    void getSectionsByCourseId_shouldAllowEnrolledStudent_whenCourseIsArchived() {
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

        SectionResponse sectionResponse = new SectionResponse();
        sectionResponse.setId(sectionId);
        sectionResponse.setTitle("Section 100");
        sectionResponse.setOrderIndex(1);
        sectionResponse.setCourseId(courseId);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId))
                .thenReturn(true);

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(sectionMapper.toResponse(section))
                .thenReturn(sectionResponse);

        // act
        List<SectionResponse> result =
                sectionService.getSectionsByCourseId(courseId, currentUser);

        // assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(sectionId);
        assertThat(result.get(0).getCourseId()).isEqualTo(courseId);
        assertThat(result.get(0).getTitle()).isEqualTo("Section 100");

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        verify(sectionRepository).findByCourseIdOrderByOrderIndexAsc(courseId);
    }

    @Test
    void getSectionsByCourseId_shouldDenyStudent_whenCourseIsArchivedAndStudentIsNotEnrolled() {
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
                sectionService.getSectionsByCourseId(courseId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view sections of this course");

        verify(enrollmentRepository).existsByStudentIdAndCourseId(studentId, courseId);
        verify(sectionRepository, never()).findByCourseIdOrderByOrderIndexAsc(anyLong());
    }

    @Test
    void getSectionsByCourseId_shouldDenyStudent_whenCourseIsDraft() {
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

        // act + assert
        assertThatThrownBy(() ->
                sectionService.getSectionsByCourseId(courseId, currentUser)
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not allowed to view sections of this course");

        verify(sectionRepository, never()).findByCourseIdOrderByOrderIndexAsc(anyLong());
    }

    @Test
    void getSectionsByCourseId_shouldAllowInstructor_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);

        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        SectionResponse sectionResponse = new SectionResponse();
        sectionResponse.setId(sectionId);
        sectionResponse.setTitle("Section 100");
        sectionResponse.setOrderIndex(1);
        sectionResponse.setCourseId(courseId);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId))
                .thenReturn(List.of(section));

        when(sectionMapper.toResponse(section))
                .thenReturn(sectionResponse);

        // act
        List<SectionResponse> result =
                sectionService.getSectionsByCourseId(courseId, currentUser);

        // assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(sectionId);

        verify(sectionRepository).findByCourseIdOrderByOrderIndexAsc(courseId);
    }

    @Test
    void createSection_shouldCreateSection_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        Section lastSection = TestDataFactory.section(99L, course);
        lastSection.setOrderIndex(3);

        CreateSectionRequest request = new CreateSectionRequest();
        request.setTitle("  Introduction  ");

        Section mappedSection = new Section();

        Section savedSection = TestDataFactory.section(sectionId, course);
        savedSection.setTitle("Introduction");
        savedSection.setOrderIndex(4);

        SectionResponse response = new SectionResponse();
        response.setId(sectionId);
        response.setTitle("Introduction");
        response.setOrderIndex(4);
        response.setCourseId(courseId);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.existsByCourseIdAndTitleIgnoreCase(courseId, "Introduction"))
                .thenReturn(false);

        when(sectionMapper.toEntity(request))
                .thenReturn(mappedSection);

        when(sectionRepository.findTopByCourseIdOrderByOrderIndexDesc(courseId))
                .thenReturn(Optional.of(lastSection));

        when(sectionRepository.save(mappedSection))
                .thenReturn(savedSection);

        when(sectionMapper.toResponse(savedSection))
                .thenReturn(response);

        // act
        SectionResponse result =
                sectionService.createSection(courseId, request, currentUser);

        // assert
        assertThat(result.getId()).isEqualTo(sectionId);
        assertThat(result.getTitle()).isEqualTo("Introduction");
        assertThat(result.getOrderIndex()).isEqualTo(4);

        assertThat(mappedSection.getTitle()).isEqualTo("Introduction");
        assertThat(mappedSection.getCourse()).isEqualTo(course);
        assertThat(mappedSection.getOrderIndex()).isEqualTo(4);

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
        verify(sectionRepository).save(mappedSection);
    }

    @Test
    void createSection_shouldThrowBadRequest_whenTitleAlreadyExists() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);

        CreateSectionRequest request = new CreateSectionRequest();
        request.setTitle("Introduction");

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.existsByCourseIdAndTitleIgnoreCase(courseId, "Introduction"))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                sectionService.createSection(courseId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Section title already exists in this course");

        verify(sectionRepository, never()).save(any());
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void updateSection_shouldUpdateTitle_whenInstructorOwnsCourse() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);
        section.setTitle("Old title");

        UpdateSectionRequest request = new UpdateSectionRequest();
        request.setTitle("  New title  ");

        SectionResponse response = new SectionResponse();
        response.setId(sectionId);
        response.setTitle("New title");
        response.setCourseId(courseId);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(sectionRepository.existsByCourseIdAndTitleIgnoreCaseAndIdNot(
                courseId,
                "New title",
                sectionId
        )).thenReturn(false);

        when(sectionRepository.save(section))
                .thenReturn(section);

        when(sectionMapper.toResponse(section))
                .thenReturn(response);

        // act
        SectionResponse result =
                sectionService.updateSection(sectionId, request, currentUser);

        // assert
        assertThat(result.getTitle()).isEqualTo("New title");
        assertThat(section.getTitle()).isEqualTo("New title");

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
        verify(sectionRepository).save(section);
    }

    @Test
    void updateSection_shouldThrowBadRequest_whenNoValidFieldsProvided() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        UpdateSectionRequest request = new UpdateSectionRequest();
        request.setTitle("   ");

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        // act + assert
        assertThatThrownBy(() ->
                sectionService.updateSection(sectionId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("No valid fields provided for update");

        verify(sectionRepository, never()).save(any());
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void deleteSection_shouldDeleteSection_whenSectionHasNoLessons() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(lessonRepository.existsBySectionId(sectionId))
                .thenReturn(false);

        // act
        MessageResponse response =
                sectionService.deleteSection(sectionId, currentUser);

        // assert
        assertThat(response.getMessage())
                .isEqualTo("Section with id: 100 has been deleted successfully");

        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
        verify(sectionRepository).delete(section);
    }

    @Test
    void deleteSection_shouldThrowBadRequest_whenSectionContainsLessons() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;
        Long sectionId = 100L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);
        Section section = TestDataFactory.section(sectionId, course);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(sectionRepository.findById(sectionId))
                .thenReturn(Optional.of(section));

        when(lessonRepository.existsBySectionId(sectionId))
                .thenReturn(true);

        // act + assert
        assertThatThrownBy(() ->
                sectionService.deleteSection(sectionId, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Cannot delete section that contains lessons");

        verify(sectionRepository, never()).delete(any());
        verifyNoInteractions(courseWorkflowService);
    }

    @Test
    void reorderSections_shouldReorderSectionsSuccessfully() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.PUBLISHED, instructor);

        Section section1 = TestDataFactory.section(1L, course);
        section1.setOrderIndex(1);

        Section section2 = TestDataFactory.section(2L, course);
        section2.setOrderIndex(2);

        ReorderSectionsRequest request = new ReorderSectionsRequest();
        request.setSectionIds(List.of(2L, 1L));

        SectionResponse response1 = new SectionResponse();
        response1.setId(1L);
        response1.setOrderIndex(2);

        SectionResponse response2 = new SectionResponse();
        response2.setId(2L);
        response2.setOrderIndex(1);

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        List<Section> sections = Arrays.asList(section1, section2);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseId(courseId))
                .thenReturn(sections);

        when(sectionRepository.saveAll(sections))
                .thenReturn(sections);

        when(sectionMapper.toResponse(section1))
                .thenReturn(response1);

        when(sectionMapper.toResponse(section2))
                .thenReturn(response2);

        // act
        List<SectionResponse> result =
                sectionService.reorderSections(courseId, request, currentUser);

        // assert
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(2L);
        assertThat(result.get(0).getOrderIndex()).isEqualTo(1);
        assertThat(result.get(1).getId()).isEqualTo(1L);
        assertThat(result.get(1).getOrderIndex()).isEqualTo(2);

        verify(sectionRepository).flush();
        verify(courseWorkflowService).moveCourseToDraftIfPublished(course);
    }

    @Test
    void reorderSections_shouldThrowBadRequest_whenDuplicateIdsProvided() {
        // arrange
        Long instructorId = 2L;
        Long courseId = 10L;

        User instructor = TestDataFactory.user(instructorId, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(courseId, CourseStatus.DRAFT, instructor);

        Section section1 = TestDataFactory.section(1L, course);
        Section section2 = TestDataFactory.section(2L, course);

        ReorderSectionsRequest request = new ReorderSectionsRequest();
        request.setSectionIds(List.of(1L, 1L));

        CustomUserDetails currentUser = new CustomUserDetails(instructor);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(sectionRepository.findByCourseId(courseId))
                .thenReturn(List.of(section1, section2));

        // act + assert
        assertThatThrownBy(() ->
                sectionService.reorderSections(courseId, request, currentUser)
        )
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Duplicate section ids are not allowed in reorder request");

        verify(sectionRepository, never()).saveAll(any());
        verify(sectionRepository, never()).flush();
    }



}