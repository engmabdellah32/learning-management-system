package com.global.lms.service;

import com.global.lms.dto.*;
import com.global.lms.entity.*;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.CourseMapper;
import com.global.lms.mapper.LessonMapper;
import com.global.lms.repository.*;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.specification.CourseSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class CourseService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "title", "status", "createdAt", "updatedAt"
    );

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final CourseMapper courseMapper;
    private final LessonMapper lessonMapper;
    private final LessonRepository lessonRepository;
    private final SectionRepository sectionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final ChoiceRepository choiceRepository;
    private final ProgressionService progressionService;


    public CourseResponse createCourse(CreateCourseRequest request, CustomUserDetails currentUser) {
        User instructor;

        if (currentUser.getUser().getRole() == Role.ADMIN) {
            if (request.getInstructorId() == null) {
                throw new BadRequestException("Instructor id is required when admin creates a course");
            }

            instructor = userRepository.findByIdAndActiveTrue(request.getInstructorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Instructor not found"));

            if (instructor.getRole() != Role.INSTRUCTOR) {
                throw new BadRequestException("Assigned user must have INSTRUCTOR role");
            }
        } else if (currentUser.getUser().getRole() == Role.INSTRUCTOR) {
            instructor = userRepository.findByIdAndActiveTrue(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Instructor not found"));
        } else {
            throw new AccessDeniedException("You are not allowed to create courses");
        }

        Course course = courseMapper.toEntity(request);
        course.setInstructor(instructor);
        course.setStatus(CourseStatus.DRAFT);
        course.setCreatedAt(now());
        course.setUpdatedAt(now());

        Course createdCourse = courseRepository.save(course);
        return courseMapper.toResponse(createdCourse);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CourseResponse> findAllCourses(CustomUserDetails currentUser,
                                                        CourseStatus status,
                                                        int page,
                                                        String search,
                                                        int size,
                                                        String sortBy,
                                                        String sortDir) {
        validateSortBy(sortBy);

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Role role = currentUser.getUser().getRole();

        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

        Specification<Course> spec = Specification.allOf();

        if (role == Role.ADMIN) {
            if (status != null) {
                spec = spec.and(CourseSpecification.hasStatus(status));
            }

        } else if (role == Role.STUDENT) {
            CourseStatus effectiveStatus = status != null ? status : CourseStatus.PUBLISHED;

            if (effectiveStatus != CourseStatus.PUBLISHED) {
                throw new AccessDeniedException("Students can only view published courses");
            }

            spec = spec.and(CourseSpecification.publishedOnly());

        } else {
            User instructor = userRepository.findByIdAndActiveTrue(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Instructor not found"));

            if (status != null) {
                if (status == CourseStatus.PUBLISHED) {
                    spec = spec.and(CourseSpecification.publishedOrOwnedBy(instructor));
                } else {
                    spec = spec.and(CourseSpecification.hasInstructor(instructor))
                            .and(CourseSpecification.hasStatus(status));
                }
            } else {
                spec = spec.and(CourseSpecification.publishedOrOwnedBy(instructor));
            }
        }

        if (normalizedSearch != null) {
            spec = spec.and(CourseSpecification.titleOrDescriptionOrInstructorNameContains(normalizedSearch));
        }

        Page<Course> coursesPage = courseRepository.findAll(spec, pageable);

        return new PagedResponse<>(
                coursesPage.getContent().stream().map(courseMapper::toResponse).toList(),
                coursesPage.getNumber(),
                coursesPage.getSize(),
                coursesPage.getTotalElements(),
                coursesPage.getTotalPages(),
                coursesPage.isLast()
        );
    }

    @Transactional(readOnly = true)
    public CourseResponse findCourseById(Long id, CustomUserDetails currentUser) {
        Course course = getCourseOrThrow(id);

        validateCourseReadAccess(course, currentUser);

        return courseMapper.toResponse(course);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CourseResponse> getMyInstructingCourses(CustomUserDetails currentUser,
                                                                 CourseStatus status,
                                                                 int page,
                                                                 String search,
                                                                 int size,
                                                                 String sortBy,
                                                                 String sortDir) {
        validateSortBy(sortBy);

        User instructor = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Instructor not found"));

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

        Specification<Course> spec = CourseSpecification.hasInstructor(instructor);

        if (status != null) {
            spec = spec.and(CourseSpecification.hasStatus(status));
        }

        if (normalizedSearch != null) {
            spec = spec.and(CourseSpecification.titleOrDescriptionOrInstructorNameContains(normalizedSearch));
        }

        Page<Course> coursesPage = courseRepository.findAll(spec, pageable);

        return new PagedResponse<>(
                coursesPage.getContent().stream().map(courseMapper::toResponse).toList(),
                coursesPage.getNumber(),
                coursesPage.getSize(),
                coursesPage.getTotalElements(),
                coursesPage.getTotalPages(),
                coursesPage.isLast()
        );
    }
    public CourseResponse updateCourse(Long id,
                                       UpdateCourseRequest request,
                                       CustomUserDetails currentUser) {

        Course course = getCourseOrThrow(id);

        validateCourseUpdatePermission(course, currentUser);

        boolean changed = false;

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            String normalizedTitle = request.getTitle().trim();

            if (!normalizedTitle.equals(course.getTitle())) {
                course.setTitle(normalizedTitle);
                changed = true;
            }
        }

        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            String normalizedDescription = request.getDescription().trim();

            if (!normalizedDescription.equals(course.getDescription())) {
                course.setDescription(normalizedDescription);
                changed = true;
            }
        }

        if (!changed) {
            throw new BadRequestException("No changes detected");
        }

        if (currentUser.getUser().getRole() == Role.INSTRUCTOR
                && course.getStatus() == CourseStatus.PUBLISHED) {
            course.setStatus(CourseStatus.DRAFT);
        }

        course.setUpdatedAt(now());

        Course updatedCourse = courseRepository.save(course);
        return courseMapper.toResponse(updatedCourse);
    }

    public CourseResponse draftCourse(Long id, CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        Course course = getCourseOrThrow(id);

        course.setStatus(CourseStatus.DRAFT);
        course.setUpdatedAt(now());

        Course updatedCourse = courseRepository.save(course);
        return courseMapper.toResponse(updatedCourse);
    }

    public CourseResponse publishCourse(Long id, CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        Course course = getCourseOrThrow(id);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new BadRequestException("Only draft courses can be published");
        }

        validateCourseBeforePublish(course);

        course.setStatus(CourseStatus.PUBLISHED);
        course.setUpdatedAt(now());

        Course updatedCourse = courseRepository.save(course);
        return courseMapper.toResponse(updatedCourse);
    }

    public MessageResponse deleteCourse(Long id, CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        Course course = getCourseOrThrow(id);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new BadRequestException("Only draft courses can be deleted");
        }

        if (enrollmentRepository.existsByCourseId(id)) {
            throw new BadRequestException("Course cannot be deleted because it has enrollments");
        }

        courseRepository.delete(course);

        return new MessageResponse("Course with id: " + id + " has been deleted successfully");
    }

    public CourseResponse archiveCourse(Long id, CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        Course course = getCourseOrThrow(id);

        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new BadRequestException("Course is already archived");
        }

        course.setStatus(CourseStatus.ARCHIVED);
        course.setUpdatedAt(now());

        Course updatedCourse = courseRepository.save(course);
        return courseMapper.toResponse(updatedCourse);
    }

    public CourseResponse restoreCourseToDraft(Long id, CustomUserDetails currentUser) {
        validateAdmin(currentUser);

        Course course = getCourseOrThrow(id);

        if (course.getStatus() != CourseStatus.ARCHIVED) {
            throw new BadRequestException("Only archived courses can be restored to draft");
        }

        course.setStatus(CourseStatus.DRAFT);
        course.setUpdatedAt(now());

        Course updatedCourse = courseRepository.save(course);
        return courseMapper.toResponse(updatedCourse);
    }

    @Transactional(readOnly = true)
    public CourseContentResponse getCourseContent(Long courseId,
                                                  CustomUserDetails currentUser) {

        Course course = getCourseOrThrow(courseId);

        validateCourseContentAccess(course, currentUser);

        List<Section> sections = sectionRepository
                .findByCourseIdOrderByOrderIndexAsc(courseId);

        List<Lesson> lessons = lessonRepository.findBySectionCourseId(courseId)
                .stream()
                .sorted(Comparator
                        .comparing((Lesson lesson) -> lesson.getSection().getOrderIndex())
                        .thenComparing(Lesson::getOrderIndex))
                .toList();

        Map<Long, LocalDateTime> completedLessonsMap = getCompletedLessonsMap(courseId, currentUser);

        Map<Long, SectionLockInfo> sectionLockInfoMap = getSectionLockInfoMap(sections, currentUser);

        Long nextLessonId = getNextLessonId(lessons, completedLessonsMap, currentUser);

        Map<Long, List<Lesson>> lessonsBySection = lessons.stream()
                .collect(Collectors.groupingBy(
                        lesson -> lesson.getSection().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<SectionWithLessonsResponse> sectionResponses = sections.stream()
                .map(section -> {

                    SectionLockInfo sectionLockInfo = sectionLockInfoMap.getOrDefault(
                            section.getId(),
                            SectionLockInfo.unlocked()
                    );

                    List<LessonResponse> lessonResponses =
                            lessonsBySection.getOrDefault(section.getId(), List.of())
                                    .stream()
                                    .map(lesson -> {
                                        LessonResponse response = lessonMapper.toResponse(lesson);

                                        if (currentUser.getUser().getRole() == Role.STUDENT) {
                                            LocalDateTime completedAt = completedLessonsMap.get(lesson.getId());

                                            response.setCompleted(completedAt != null);
                                            response.setCompletedAt(completedAt);
                                            response.setLocked(sectionLockInfo.locked());
                                            response.setLockReason(sectionLockInfo.lockReason());

                                            if (sectionLockInfo.locked()) {
                                                response.setTextContent(null);
                                                response.setVideoUrl(null);
                                                response.setPdfUrl(null);
                                            }

                                        } else {
                                            response.setCompleted(null);
                                            response.setCompletedAt(null);
                                            response.setLocked(null);
                                            response.setLockReason(null);
                                        }

                                        return response;
                                    })
                                    .toList();

                    SectionWithLessonsResponse response = new SectionWithLessonsResponse();
                    response.setId(section.getId());
                    response.setTitle(section.getTitle());
                    response.setOrderIndex(section.getOrderIndex());
                    response.setLessons(lessonResponses);

                    return response;
                })
                .toList();

        CourseContentResponse response = new CourseContentResponse();
        response.setCourseId(course.getId());
        response.setCourseTitle(course.getTitle());
        response.setNextLessonId(nextLessonId);
        response.setSections(sectionResponses);

        return response;
    }

    private void validateAdmin(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admin can perform this action");
        }
    }

    private void validateCourseUpdatePermission(Course course, CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() == Role.ADMIN) {
            return;
        }

        if (currentUser.getUser().getRole() == Role.INSTRUCTOR &&
                course.getInstructor().getId().equals(currentUser.getId())) {
            return;
        }

        throw new AccessDeniedException("You are not allowed to update this course");
    }

    private void validateCourseBeforePublish(Course course) {
        if (course.getTitle() == null || course.getTitle().isBlank()) {
            throw new BadRequestException("Course title is required before publishing");
        }

        if (course.getDescription() == null || course.getDescription().isBlank()) {
            throw new BadRequestException("Course description is required before publishing");
        }

        if (course.getInstructor() == null || !course.getInstructor().isActive()) {
            throw new BadRequestException("Course instructor must be active before publishing");
        }

        List<Section> sections = sectionRepository.findByCourseIdOrderByOrderIndexAsc(course.getId());

        if (sections.isEmpty()) {
            throw new BadRequestException("Course must have at least one section before publishing");
        }

        for (Section section : sections) {
            validateSectionBeforePublish(section);
        }
    }

    private void validateSectionBeforePublish(Section section) {
        boolean hasLessons = lessonRepository.existsBySectionId(section.getId());

        if (!hasLessons) {
            throw new BadRequestException(
                    "Section '" + section.getTitle() + "' must have at least one lesson before publishing"
            );
        }

        quizRepository.findBySectionId(section.getId())
                .ifPresent(this::validateQuizBeforePublish);
    }

    private void validateQuizBeforePublish(Quiz quiz) {
        long questionsCount = questionRepository.countByQuizId(quiz.getId());

        if (questionsCount == 0) {
            throw new BadRequestException(
                    "Quiz '" + quiz.getTitle() + "' must have at least one question before publishing"
            );
        }

        List<Question> questions = questionRepository.findByQuizIdOrderByOrderIndexAsc(quiz.getId());

        for (Question question : questions) {
            validateQuestionBeforePublish(question);
        }
    }

    private void validateQuestionBeforePublish(Question question) {
        long choicesCount = choiceRepository.countByQuestionId(question.getId());

        if (choicesCount < 2) {
            throw new BadRequestException(
                    "Question with id " + question.getId() + " must have at least 2 choices before publishing"
            );
        }

        long correctChoicesCount = choiceRepository.countByQuestionIdAndCorrectTrue(question.getId());

        if (correctChoicesCount != 1) {
            throw new BadRequestException(
                    "Question with id " + question.getId() + " must have exactly one correct choice before publishing"
            );
        }
    }

    private void validateSortBy(String sortBy) {
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new BadRequestException("Invalid sortBy value: " + sortBy);
        }
    }

    private Course getCourseOrThrow(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    private void validateCourseReadAccess(Course course, CustomUserDetails currentUser) {
        Role role = currentUser.getUser().getRole();

        if (role == Role.ADMIN) {
            return;
        }

        if (role == Role.STUDENT) {
            if (course.getStatus() == CourseStatus.PUBLISHED) {
                return;
            }

            boolean isEnrolled = enrollmentRepository
                    .existsByStudentIdAndCourseId(currentUser.getId(), course.getId());

            if (isEnrolled && course.getStatus() == CourseStatus.ARCHIVED) {
                return;
            }

            throw new AccessDeniedException("You are not allowed to view this course");
        }

        if (role == Role.INSTRUCTOR) {
            if (course.getInstructor().getId().equals(currentUser.getId())
                    || course.getStatus() == CourseStatus.PUBLISHED) {
                return;
            }
        }

        throw new AccessDeniedException("You are not allowed to view this course");
    }

    private void validateCourseContentAccess(Course course,
                                             CustomUserDetails currentUser) {

        Role role = currentUser.getUser().getRole();

        if (role == Role.ADMIN) return;

        if (role == Role.INSTRUCTOR &&
                course.getInstructor().getId().equals(currentUser.getId())) {
            return;
        }

        if (role == Role.STUDENT) {

            boolean isEnrolled = enrollmentRepository
                    .existsByStudentIdAndCourseId(currentUser.getId(), course.getId());

            if (!isEnrolled) {
                throw new BadRequestException("You must enroll in the course to access its content");
            }

            if (course.getStatus() == CourseStatus.DRAFT) {
                throw new BadRequestException(
                        "This course is temporarily under review and will be available again soon."
                );
            }
            return;
        }

        throw new AccessDeniedException("You are not allowed to access this content");
    }

    private Map<Long, LocalDateTime> getCompletedLessonsMap(Long courseId,
                                                            CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            return Map.of();
        }

        return lessonCompletionRepository
                .findByStudentIdAndLessonSectionCourseId(currentUser.getId(), courseId)
                .stream()
                .collect(Collectors.toMap(
                        completion -> completion.getLesson().getId(),
                        LessonCompletion::getCompletedAt
                ));
    }

    private Long getNextLessonId(List<Lesson> lessons,
                                 Map<Long, LocalDateTime> completedLessonsMap,
                                 CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            return null;
        }

        return lessons.stream()
                .filter(lesson -> !completedLessonsMap.containsKey(lesson.getId()))
                .map(Lesson::getId)
                .findFirst()
                .orElse(null);
    }

    private Map<Long, SectionLockInfo> getSectionLockInfoMap(List<Section> sections,
                                                             CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            return Map.of();
        }

        Map<Long, SectionLockInfo> result = new HashMap<>();

        for (Section section : sections) {
            boolean locked = progressionService.isSectionLockedForStudent(section, currentUser.getId());

            result.put(
                    section.getId(),
                    locked
                            ? SectionLockInfo.locked(ProgressionService.PREVIOUS_SECTION_QUIZ_REQUIRED_MESSAGE)
                            : SectionLockInfo.unlocked()
            );
        }

        return result;
    }

    private record SectionLockInfo(boolean locked, String lockReason) {

        static SectionLockInfo unlocked() {
            return new SectionLockInfo(false, null);
        }

        static SectionLockInfo locked(String reason) {
            return new SectionLockInfo(true, reason);
        }
    }
}