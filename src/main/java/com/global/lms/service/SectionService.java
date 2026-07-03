package com.global.lms.service;

import com.global.lms.dto.*;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Role;
import com.global.lms.entity.Section;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.SectionMapper;
import com.global.lms.repository.CourseRepository;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.LessonRepository;
import com.global.lms.repository.SectionRepository;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class SectionService {

    private final SectionRepository sectionRepository;
    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final SectionMapper sectionMapper;
    private final CourseWorkflowService courseWorkflowService;
    private final EnrollmentRepository enrollmentRepository;

    public SectionResponse createSection(Long courseId,
                                         CreateSectionRequest request,
                                         CustomUserDetails currentUser) {
        Course course = getCourseOrThrow(courseId);
        validateSectionManagementAccess(course, currentUser);

        String normalizedTitle = normalizeTitle(request.getTitle());
        validateDuplicateSectionTitle(courseId, normalizedTitle);

        Section section = sectionMapper.toEntity(request);
        section.setTitle(normalizedTitle);
        section.setCourse(course);
        section.setOrderIndex(getNextOrderIndex(courseId));

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        Section savedSection = sectionRepository.save(section);
        return sectionMapper.toResponse(savedSection);
    }

    @Transactional(readOnly = true)
    public List<SectionResponse> getSectionsByCourseId(Long courseId, CustomUserDetails currentUser) {
        Course course = getCourseOrThrow(courseId);
        validateSectionReadAccess(course, currentUser);

        return sectionRepository.findByCourseIdOrderByOrderIndexAsc(courseId)
                .stream()
                .map(sectionMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SectionResponse getSectionById(Long sectionId, CustomUserDetails currentUser) {
        Section section = getSectionOrThrow(sectionId);
        validateSectionReadAccess(section.getCourse(), currentUser);

        return sectionMapper.toResponse(section);
    }

    public SectionResponse updateSection(Long sectionId,
                                         UpdateSectionRequest request,
                                         CustomUserDetails currentUser) {
        Section section = getSectionOrThrow(sectionId);
        Course course = section.getCourse();

        validateSectionManagementAccess(course, currentUser);

        boolean changed = false;

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            String normalizedTitle = normalizeTitle(request.getTitle());
            validateDuplicateSectionTitleForUpdate(course.getId(), section.getId(), normalizedTitle);

            section.setTitle(normalizedTitle);
            changed = true;
        }

        if (!changed) {
            throw new BadRequestException("No valid fields provided for update");
        }

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        Section updatedSection = sectionRepository.save(section);
        return sectionMapper.toResponse(updatedSection);
    }

    public MessageResponse deleteSection(Long sectionId, CustomUserDetails currentUser) {
        Section section = getSectionOrThrow(sectionId);
        Course course = section.getCourse();

        validateSectionManagementAccess(course, currentUser);

        if (lessonRepository.existsBySectionId(sectionId)) {
            throw new BadRequestException("Cannot delete section that contains lessons");
        }

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        sectionRepository.delete(section);

        return new MessageResponse("Section with id: " + sectionId + " has been deleted successfully");
    }

    public List<SectionResponse> reorderSections(Long courseId,
                                                 ReorderSectionsRequest request,
                                                 CustomUserDetails currentUser) {
        Course course = getCourseOrThrow(courseId);
        validateSectionManagementAccess(course, currentUser);

        List<Section> sections = sectionRepository.findByCourseId(courseId);
        List<Long> requestedIds = request.getSectionIds();

        if (sections.isEmpty()) {
            throw new BadRequestException("No sections found for this course");
        }

        if (requestedIds.size() != sections.size()) {
            throw new BadRequestException("All course sections must be included in reorder request");
        }

        long distinctCount = requestedIds.stream().distinct().count();
        if (distinctCount != requestedIds.size()) {
            throw new BadRequestException("Duplicate section ids are not allowed in reorder request");
        }

        List<Long> actualIds = sections.stream()
                .map(Section::getId)
                .toList();

        if (!actualIds.containsAll(requestedIds) || !requestedIds.containsAll(actualIds)) {
            throw new BadRequestException("Reorder request must contain only section ids belonging to this course");
        }

        List<Long> currentOrder = sections.stream()
                .sorted(java.util.Comparator.comparing(Section::getOrderIndex))
                .map(Section::getId)
                .toList();

        if (currentOrder.equals(requestedIds)) {
            throw new BadRequestException("Sections are already in the requested order");
        }

        java.util.Map<Long, Section> sectionMap = sections.stream()
                .collect(java.util.stream.Collectors.toMap(Section::getId, section -> section));

        for (int i = 0; i < requestedIds.size(); i++) {
            Long sectionId = requestedIds.get(i);
            Section section = sectionMap.get(sectionId);
            section.setOrderIndex(-(i + 1));
        }

        sectionRepository.saveAll(sections);
        sectionRepository.flush();

        for (int i = 0; i < requestedIds.size(); i++) {
            Long sectionId = requestedIds.get(i);
            Section section = sectionMap.get(sectionId);
            section.setOrderIndex(i + 1);
        }

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        List<Section> savedSections = sectionRepository.saveAll(sections);

        return savedSections.stream()
                .sorted(java.util.Comparator.comparing(Section::getOrderIndex))
                .map(sectionMapper::toResponse)
                .toList();
    }

    //Helper Methods

    private Course getCourseOrThrow(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    private Section getSectionOrThrow(Long sectionId) {
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section not found"));
    }

    private void validateSectionManagementAccess(Course course, CustomUserDetails currentUser) {
        Role role = currentUser.getUser().getRole();

        if (role == Role.ADMIN) {
            return;
        }

        if (role == Role.INSTRUCTOR && course.getInstructor().getId().equals(currentUser.getId())) {
            return;
        }

        throw new AccessDeniedException("You are not allowed to manage this section");
    }

    private void validateSectionReadAccess(Course course, CustomUserDetails currentUser) {
        Role role = currentUser.getUser().getRole();

        if (role == Role.ADMIN) {
            return;
        }

        if (role == Role.STUDENT) {
            if (course.getStatus() == CourseStatus.PUBLISHED) {
                return;
            }

            if (course.getStatus() == CourseStatus.ARCHIVED) {
                boolean isEnrolled = enrollmentRepository
                        .existsByStudentIdAndCourseId(currentUser.getId(), course.getId());

                if (isEnrolled) {
                    return;
                }
            }

            throw new AccessDeniedException("You are not allowed to view sections of this course");
        }

        if (role == Role.INSTRUCTOR) {
            if (course.getInstructor().getId().equals(currentUser.getId())
                    || course.getStatus() == CourseStatus.PUBLISHED) {
                return;
            }
        }

        throw new AccessDeniedException("You are not allowed to view these sections");
    }

    private int getNextOrderIndex(Long courseId) {
        return sectionRepository.findTopByCourseIdOrderByOrderIndexDesc(courseId)
                .map(section -> section.getOrderIndex() + 1)
                .orElse(1);
    }

    private String normalizeTitle(String title) {
        return title == null ? null : title.trim();
    }

    private void validateDuplicateSectionTitle(Long courseId, String title) {
        if (sectionRepository.existsByCourseIdAndTitleIgnoreCase(courseId, title)) {
            throw new BadRequestException("Section title already exists in this course");
        }
    }

    private void validateDuplicateSectionTitleForUpdate(Long courseId, Long sectionId, String title) {
        if (sectionRepository.existsByCourseIdAndTitleIgnoreCaseAndIdNot(courseId, title, sectionId)) {
            throw new BadRequestException("Section title already exists in this course");
        }
    }
}