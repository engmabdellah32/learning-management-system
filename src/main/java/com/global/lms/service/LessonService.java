package com.global.lms.service;

import com.global.lms.dto.*;
import com.global.lms.entity.*;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.LessonMapper;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.LessonCompletionRepository;
import com.global.lms.repository.LessonRepository;
import com.global.lms.repository.SectionRepository;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class LessonService {

    private final LessonRepository lessonRepository;
    private final SectionRepository sectionRepository;
    private final LessonMapper lessonMapper;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final ProgressionService progressionService;
    private final CourseWorkflowService courseWorkflowService;
    private final EnrollmentRepository enrollmentRepository;

    public LessonResponse createLesson(Long sectionId,
                                       CreateLessonRequest request,
                                       CustomUserDetails currentUser) {
        Section section = getSectionOrThrow(sectionId);
        Course course = section.getCourse();

        validateLessonManagementAccess(course, currentUser);

        String normalizedTitle = normalizeTitle(request.getTitle());
        validateDuplicateLessonTitle(sectionId, normalizedTitle);
        validateLessonContent(request.getContentType(), request.getTextContent(), request.getVideoUrl(), request.getPdfUrl());

        Lesson lesson = lessonMapper.toEntity(request);
        lesson.setTitle(normalizedTitle);
        lesson.setSection(section);
        lesson.setOrderIndex(getNextOrderIndex(sectionId));

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        Lesson savedLesson = lessonRepository.save(lesson);
        return lessonMapper.toResponse(savedLesson);
    }

    @Transactional(readOnly = true)
    public List<LessonResponse> getLessonsBySectionId(Long sectionId,
                                                      CustomUserDetails currentUser) {
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section not found"));

        Course course = section.getCourse();

        validateLessonReadAccess(course, currentUser);

        List<Lesson> lessons = lessonRepository.findBySectionIdOrderByOrderIndexAsc(sectionId);

        Map<Long, LocalDateTime> completedLessonsMap = getCompletedLessonsMapForSection(sectionId, currentUser);

        boolean sectionLocked = currentUser.getUser().getRole() == Role.STUDENT
                && progressionService.isSectionLockedForStudent(section, currentUser.getId());

        return lessons.stream()
                .map(lesson -> {
                    LessonResponse response = lessonMapper.toResponse(lesson);
                    applyStudentLessonState(response, lesson, currentUser, completedLessonsMap, sectionLocked);
                    return response;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public LessonResponse getLessonById(Long lessonId, CustomUserDetails currentUser) {
        Lesson lesson = getLessonOrThrow(lessonId);

        Course course = lesson.getSection().getCourse();

        validateLessonReadAccess(course, currentUser);

        LessonResponse response = lessonMapper.toResponse(lesson);

        Map<Long, LocalDateTime> completedLessonsMap =
                getCompletedLessonsMapForSingleLesson(lesson, currentUser);

        boolean sectionLocked = currentUser.getUser().getRole() == Role.STUDENT
                && progressionService.isSectionLockedForStudent(lesson.getSection(), currentUser.getId());

        applyStudentLessonState(response, lesson, currentUser, completedLessonsMap, sectionLocked);

        return response;
    }

    public LessonResponse updateLesson(Long lessonId,
                                       UpdateLessonRequest request,
                                       CustomUserDetails currentUser) {
        Lesson lesson = getLessonOrThrow(lessonId);
        Section section = lesson.getSection();
        Course course = section.getCourse();

        validateLessonManagementAccess(course, currentUser);

        boolean changed = false;

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            String normalizedTitle = normalizeTitle(request.getTitle());

            if (!normalizedTitle.equals(lesson.getTitle())) {
                validateDuplicateLessonTitleForUpdate(section.getId(), lesson.getId(), normalizedTitle);
                lesson.setTitle(normalizedTitle);
                changed = true;
            }
        }

        LessonContentType finalContentType =
                request.getContentType() != null ? request.getContentType() : lesson.getContentType();

        String finalTextContent;
        String finalVideoUrl;
        String finalPdfUrl;

        if (request.getContentType() != null) {
            finalTextContent = request.getTextContent();
            finalVideoUrl = request.getVideoUrl();
            finalPdfUrl = request.getPdfUrl();
        } else {
            finalTextContent = request.getTextContent() != null ? request.getTextContent() : lesson.getTextContent();
            finalVideoUrl = request.getVideoUrl() != null ? request.getVideoUrl() : lesson.getVideoUrl();
            finalPdfUrl = request.getPdfUrl() != null ? request.getPdfUrl() : lesson.getPdfUrl();
        }

        boolean contentFieldsChanged =
                request.getContentType() != null ||
                        request.getTextContent() != null ||
                        request.getVideoUrl() != null ||
                        request.getPdfUrl() != null;

        if (contentFieldsChanged) {

            String normalizedFinalText = normalizeNullableText(finalTextContent);
            String normalizedFinalVideo = normalizeNullableText(finalVideoUrl);
            String normalizedFinalPdf = normalizeNullableText(finalPdfUrl);

            boolean isContentChanged =
                    finalContentType != lesson.getContentType() ||
                            !Objects.equals(normalizedFinalText, lesson.getTextContent()) ||
                            !Objects.equals(normalizedFinalVideo, lesson.getVideoUrl()) ||
                            !Objects.equals(normalizedFinalPdf, lesson.getPdfUrl());

            if (isContentChanged) {
                validateLessonContent(finalContentType, normalizedFinalText, normalizedFinalVideo, normalizedFinalPdf);

                lesson.setContentType(finalContentType);
                lesson.setTextContent(finalContentType == LessonContentType.TEXT ? normalizedFinalText : null);
                lesson.setVideoUrl(finalContentType == LessonContentType.VIDEO ? normalizedFinalVideo : null);
                lesson.setPdfUrl(finalContentType == LessonContentType.PDF ? normalizedFinalPdf : null);

                changed = true;
            }
        }

        if (!changed) {
            throw new BadRequestException("No changes detected");
        }

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        Lesson updatedLesson = lessonRepository.save(lesson);
        return lessonMapper.toResponse(updatedLesson);
    }

    public MessageResponse deleteLesson(Long lessonId, CustomUserDetails currentUser) {
        Lesson lesson = getLessonOrThrow(lessonId);
        Course course = lesson.getSection().getCourse();

        validateLessonManagementAccess(course, currentUser);

        lessonRepository.delete(lesson);

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        return new MessageResponse("Lesson with id: " + lessonId + " has been deleted successfully");
    }

    public List<LessonResponse> reorderLessons(Long sectionId,
                                               ReorderLessonsRequest request,
                                               CustomUserDetails currentUser) {
        Section section = getSectionOrThrow(sectionId);
        Course course = section.getCourse();

        validateLessonManagementAccess(course, currentUser);

        List<Lesson> lessons = lessonRepository.findBySectionId(sectionId);
        List<Long> requestedIds = request.getLessonIds();

        if (lessons.isEmpty()) {
            throw new BadRequestException("No lessons found for this section");
        }

        if (requestedIds.size() != lessons.size()) {
            throw new BadRequestException("All section lessons must be included in reorder request");
        }

        long distinctCount = requestedIds.stream().distinct().count();
        if (distinctCount != requestedIds.size()) {
            throw new BadRequestException("Duplicate lesson ids are not allowed in reorder request");
        }

        List<Long> actualIds = lessons.stream()
                .map(Lesson::getId)
                .toList();

        if (!actualIds.containsAll(requestedIds) || !requestedIds.containsAll(actualIds)) {
            throw new BadRequestException("Reorder request must contain only lesson ids belonging to this section");
        }

        List<Long> currentOrder = lessons.stream()
                .sorted(Comparator.comparing(Lesson::getOrderIndex))
                .map(Lesson::getId)
                .toList();

        if (currentOrder.equals(requestedIds)) {
            throw new BadRequestException("Lessons are already in the requested order");
        }

        Map<Long, Lesson> lessonMap = lessons.stream()
                .collect(Collectors.toMap(Lesson::getId, lesson -> lesson));

        for (int i = 0; i < requestedIds.size(); i++) {
            Long lessonId = requestedIds.get(i);
            Lesson lesson = lessonMap.get(lessonId);
            lesson.setOrderIndex(-(i + 1));
        }

        lessonRepository.saveAll(lessons);
        lessonRepository.flush();

        for (int i = 0; i < requestedIds.size(); i++) {
            Long lessonId = requestedIds.get(i);
            Lesson lesson = lessonMap.get(lessonId);
            lesson.setOrderIndex(i + 1);
        }

        courseWorkflowService.moveCourseToDraftIfPublished(course);

        List<Lesson> savedLessons = lessonRepository.saveAll(lessons);

        return savedLessons.stream()
                .sorted(Comparator.comparing(Lesson::getOrderIndex))
                .map(lessonMapper::toResponse)
                .toList();
    }

    private Section getSectionOrThrow(Long sectionId) {
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section not found"));
    }

    private Lesson getLessonOrThrow(Long lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found"));
    }

    private void validateLessonManagementAccess(Course course, CustomUserDetails currentUser) {
        Role role = currentUser.getUser().getRole();

        if (role == Role.ADMIN) {
            return;
        }

        if (role == Role.INSTRUCTOR && course.getInstructor().getId().equals(currentUser.getId())) {
            return;
        }

        throw new AccessDeniedException("You are not allowed to manage this lesson");
    }

    private void validateLessonReadAccess(Course course, CustomUserDetails currentUser) {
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

            throw new AccessDeniedException("You are not allowed to view lessons of this course");
        }

        if (role == Role.INSTRUCTOR) {
            if (course.getInstructor().getId().equals(currentUser.getId())
                    || course.getStatus() == CourseStatus.PUBLISHED) {
                return;
            }
        }

        throw new AccessDeniedException("You are not allowed to view these lessons");
    }

    private int getNextOrderIndex(Long sectionId) {
        return lessonRepository.findTopBySectionIdOrderByOrderIndexDesc(sectionId)
                .map(lesson -> lesson.getOrderIndex() + 1)
                .orElse(1);
    }

    private String normalizeTitle(String title) {
        return title == null ? null : title.trim();
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void validateDuplicateLessonTitle(Long sectionId, String title) {
        if (lessonRepository.existsBySectionIdAndTitleIgnoreCase(sectionId, title)) {
            throw new BadRequestException("Lesson title already exists in this section");
        }
    }

    private void validateDuplicateLessonTitleForUpdate(Long sectionId, Long lessonId, String title) {
        if (lessonRepository.existsBySectionIdAndTitleIgnoreCaseAndIdNot(sectionId, title, lessonId)) {
            throw new BadRequestException("Lesson title already exists in this section");
        }
    }

    private void validateLessonContent(LessonContentType contentType,
                                       String textContent,
                                       String videoUrl,
                                       String pdfUrl) {
        String normalizedTextContent = normalizeNullableText(textContent);
        String normalizedVideoUrl = normalizeNullableText(videoUrl);
        String normalizedPdfUrl = normalizeNullableText(pdfUrl);

        switch (contentType) {
            case TEXT -> {
                if (normalizedTextContent == null) {
                    throw new BadRequestException("Text content is required for TEXT lessons");
                }
                if (normalizedVideoUrl != null || normalizedPdfUrl != null) {
                    throw new BadRequestException("Only text content is allowed for TEXT lessons");
                }
            }
            case VIDEO -> {
                if (normalizedVideoUrl == null) {
                    throw new BadRequestException("Video URL is required for VIDEO lessons");
                }
                if (normalizedTextContent != null || normalizedPdfUrl != null) {
                    throw new BadRequestException("Only video URL is allowed for VIDEO lessons");
                }
            }
            case PDF -> {
                if (normalizedPdfUrl == null) {
                    throw new BadRequestException("PDF URL is required for PDF lessons");
                }
                if (normalizedTextContent != null || normalizedVideoUrl != null) {
                    throw new BadRequestException("Only PDF URL is allowed for PDF lessons");
                }
            }
        }
    }


    private void applyStudentLessonState(LessonResponse response,
                                         Lesson lesson,
                                         CustomUserDetails currentUser,
                                         Map<Long, LocalDateTime> completedLessonsMap,
                                         boolean sectionLocked) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            response.setCompleted(null);
            response.setCompletedAt(null);
            response.setLocked(null);
            response.setLockReason(null);
            return;
        }

        LocalDateTime completedAt = completedLessonsMap.get(lesson.getId());

        response.setCompleted(completedAt != null);
        response.setCompletedAt(completedAt);
        response.setLocked(sectionLocked);
        response.setLockReason(sectionLocked ? progressionService.PREVIOUS_SECTION_QUIZ_REQUIRED_MESSAGE : null);

        if (sectionLocked) {
            response.setTextContent(null);
            response.setVideoUrl(null);
            response.setPdfUrl(null);
        }
    }


    private Map<Long, LocalDateTime> getCompletedLessonsMapForSection(Long sectionId,
                                                                      CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            return Map.of();
        }

        return lessonCompletionRepository
                .findByStudentIdAndLessonSectionId(currentUser.getId(), sectionId)
                .stream()
                .collect(Collectors.toMap(
                        completion -> completion.getLesson().getId(),
                        LessonCompletion::getCompletedAt
                ));
    }

    private Map<Long, LocalDateTime> getCompletedLessonsMapForSingleLesson(Lesson lesson,
                                                                           CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            return Map.of();
        }

        return lessonCompletionRepository
                .findByStudentIdAndLessonId(currentUser.getId(), lesson.getId())
                .map(completion -> Map.of(lesson.getId(), completion.getCompletedAt()))
                .orElseGet(Map::of);
    }



}