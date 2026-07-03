package com.global.lms.service;

import com.global.lms.dto.CourseResponse;
import com.global.lms.dto.EnrolledCourseResponse;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.PagedResponse;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Enrollment;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.DuplicateResourceException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.CourseMapper;
import com.global.lms.mapper.EnrollmentMapper;
import com.global.lms.repository.CourseRepository;
import com.global.lms.repository.EnrollmentRepository;
import com.global.lms.repository.UserRepository;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class EnrollmentService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "enrolledAt", "title", "status", "createdAt", "updatedAt"
    );

    private static final String DRAFT_ACCESS_MESSAGE =
            "This course is temporarily under review and will be available again soon.";

    private static final String ARCHIVED_ACCESS_MESSAGE =
            "This course is archived and is only available to students who enrolled before it was archived.";

    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CourseMapper courseMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final CourseProgressService courseProgressService;

    public MessageResponse enrollInCourse(Long courseId, CustomUserDetails currentUser) {
        validateStudent(currentUser);

        User student = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new BadRequestException("Enrollment is allowed only for published courses");
        }

        if (!course.getInstructor().isActive()) {
            throw new BadRequestException("Cannot enroll in a course with an inactive instructor");
        }

        if (enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), courseId)) {
            throw new DuplicateResourceException("You are already enrolled in this course");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setEnrolledAt(now());

        enrollmentRepository.save(enrollment);

        courseProgressService.createInitialProgress(student, course);

        return new MessageResponse("You have enrolled successfully in the course");
    }

    @Transactional(readOnly = true)
    public PagedResponse<EnrolledCourseResponse> getMyEnrolledCourses(CustomUserDetails currentUser,
                                                                      CourseStatus status,
                                                                      int page,
                                                                      String search,
                                                                      int size,
                                                                      String sortBy,
                                                                      String sortDir) {
        validateStudent(currentUser);
        validateSortBy(sortBy);

        userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        Sort sort = buildSort(sortBy, sortDir);
        Pageable pageable = PageRequest.of(page, size, sort);
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

        Page<Enrollment> enrollmentsPage = enrollmentRepository.findStudentEnrollments(
                currentUser.getId(),
                status,
                normalizedSearch,
                pageable
        );

        return new PagedResponse<>(
                enrollmentsPage.getContent().stream()
                        .map(this::buildEnrolledCourseResponse)
                        .toList(),
                enrollmentsPage.getNumber(),
                enrollmentsPage.getSize(),
                enrollmentsPage.getTotalElements(),
                enrollmentsPage.getTotalPages(),
                enrollmentsPage.isLast()
        );
    }

    private EnrolledCourseResponse buildEnrolledCourseResponse(Enrollment enrollment) {
        Course course = enrollment.getCourse();
        CourseResponse courseResponse = courseMapper.toResponse(course);

        boolean accessible = isAccessibleForEnrolledStudent(course.getStatus());
        String accessMessage = getAccessMessageForEnrolledStudent(course.getStatus());

        return enrollmentMapper.toEnrolledCourseResponse(
                enrollment,
                courseResponse,
                accessible,
                accessMessage
        );
    }

    private boolean isAccessibleForEnrolledStudent(CourseStatus status) {
        return status != CourseStatus.DRAFT;
    }

    private String getAccessMessageForEnrolledStudent(CourseStatus status) {
        return switch (status) {
            case DRAFT -> DRAFT_ACCESS_MESSAGE;
            case ARCHIVED -> ARCHIVED_ACCESS_MESSAGE;
            default -> null;
        };
    }

    private Sort buildSort(String sortBy, String sortDir) {
        String property = switch (sortBy) {
            case "enrolledAt" -> "enrolledAt";
            case "title" -> "course.title";
            case "status" -> "course.status";
            case "createdAt" -> "course.createdAt";
            case "updatedAt" -> "course.updatedAt";
            default -> throw new BadRequestException("Invalid sortBy value: " + sortBy);
        };

        return sortDir.equalsIgnoreCase("desc")
                ? Sort.by(property).descending()
                : Sort.by(property).ascending();
    }

    private void validateStudent(CustomUserDetails currentUser) {
        if (currentUser.getUser().getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only students can perform this action");
        }
    }

    private void validateSortBy(String sortBy) {
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new BadRequestException("Invalid sortBy value: " + sortBy);
        }
    }
}