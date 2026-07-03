package com.global.lms.controller;

import com.global.lms.dto.*;
import com.global.lms.entity.CourseStatus;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.CourseProgressService;
import com.global.lms.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@Tag(name = "Courses", description = "Courses Management APIs")
public class CourseController {

    private final CourseService courseService;
    private final CourseProgressService courseProgressService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Create a new course")
    public CourseResponse createCourse(@AuthenticationPrincipal CustomUserDetails currentUser,
                                       @RequestBody @Valid CreateCourseRequest request) {
        return courseService.createCourse(request, currentUser);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    @Operation(summary = "Get All Courses with Visibility Access Rules")
    public PagedResponse<CourseResponse> getCourses(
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
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc")
            @Pattern(regexp = "asc|desc", flags = Pattern.Flag.CASE_INSENSITIVE, message = "sortDir must be either asc or desc")
            String sortDir
    ) {
        return courseService.findAllCourses(currentUser, status, page, search, size, sortBy, sortDir);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    @Operation(summary = "Get a course by ID")
    public CourseResponse getCourseById(@PathVariable Long id,
                                        @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseService.findCourseById(id, currentUser);
    }

    @GetMapping("/me/instructing")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Get owned courses by an instructor")
    public PagedResponse<CourseResponse> getMyInstructingCourses(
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
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc")
            @Pattern(regexp = "asc|desc", flags = Pattern.Flag.CASE_INSENSITIVE, message = "sortDir must be either asc or desc")
            String sortDir
    ) {
        return courseService.getMyInstructingCourses(currentUser, status, page, search, size, sortBy, sortDir);
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Publish a Draft Course")
    public CourseResponse publishCourse(@PathVariable Long id,
                                        @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseService.publishCourse(id, currentUser);
    }

    @PostMapping("/{id}/draft")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Draft a Published Course")
    public CourseResponse draftCourse(@PathVariable Long id,
                                      @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseService.draftCourse(id, currentUser);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a Course by ID")
    public MessageResponse deleteCourse(@PathVariable Long id,
                                        @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseService.deleteCourse(id, currentUser);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Update Course Details")
    public CourseResponse updateCourse(@PathVariable Long id,
                                       @RequestBody @Valid UpdateCourseRequest request,
                                       @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseService.updateCourse(id, request, currentUser);
    }

    @GetMapping("/{courseId}/content")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    @Operation(summary = "Get a Course Content with Details and Visibility Access Rules")
    public CourseContentResponse getCourseContent(@PathVariable Long courseId,
                                                  @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseService.getCourseContent(courseId, currentUser);
    }

    @PostMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Archive a Course")
    public CourseResponse archiveCourse(@PathVariable Long id,
                                        @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseService.archiveCourse(id, currentUser);
    }

    @PostMapping("/{id}/restore-to-draft")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Restore an Archived Course to Draft Courses")
    public CourseResponse restoreCourseToDraft(@PathVariable Long id,
                                               @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseService.restoreCourseToDraft(id, currentUser);
    }

    @GetMapping("/{id}/progress")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get My Course Progress as a Student")
    public CourseProgressResponse getCourseProgress(@PathVariable Long id,
                                                    @AuthenticationPrincipal CustomUserDetails currentUser) {
        return courseProgressService.getCourseProgress(id, currentUser);
    }


}