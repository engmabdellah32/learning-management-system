package com.global.lms.controller;

import com.global.lms.dto.EnrolledCourseResponse;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.PagedResponse;
import com.global.lms.entity.CourseStatus;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/courses")
@Validated
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Enrollments", description = "Enrollment Management APIs")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PostMapping("/{id}/enroll")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Enroll in a Course as a Student")
    public MessageResponse enrollInCourse(@PathVariable Long id,
                                          @AuthenticationPrincipal CustomUserDetails currentUser) {
        return enrollmentService.enrollInCourse(id, currentUser);
    }

    @GetMapping("/me/enrolled")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get my Enrolled Courses as a Student")
    public PagedResponse<EnrolledCourseResponse> getMyEnrolledCourses(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page must be greater than or equal to 0")
            int page,
            @RequestParam(required = false)
            @Size(min = 2, max = 100, message = "Search must be between 2 and 100 characters")
            String search,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 100, message = "Size must not exceed 100")
            int size,
            @RequestParam(defaultValue = "enrolledAt") String sortBy,
            @RequestParam(defaultValue = "desc")
            @Pattern(regexp = "asc|desc", flags = Pattern.Flag.CASE_INSENSITIVE, message = "sortDir must be either asc or desc")
            String sortDir
    ) {
        return enrollmentService.getMyEnrolledCourses(currentUser, status, page, search, size, sortBy, sortDir);
    }
}