package com.global.lms.controller;

import com.global.lms.dto.*;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.AdminStatsService;
import com.global.lms.service.InstructorStatsService;
import com.global.lms.service.StudentDashboardService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin", description = "Admin dashboard and statistics APIs")
public class AdminController {

    private final AdminStatsService adminStatsService;
    private final InstructorStatsService instructorStatsService;
    private final StudentDashboardService studentDashboardService;

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get Admin Dashboard Statistics")
    public AdminStatsResponse getStats() {
        return adminStatsService.getStats();
    }

    @GetMapping("/instructors/{instructorId}/stats")
    @Operation(summary = "Get Instructor Stats by ID for Admin")
    @PreAuthorize("hasRole('ADMIN')")
    public InstructorStatsResponse getInstructorStatsById(
            @PathVariable Long instructorId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return instructorStatsService.getStatsByInstructorId(instructorId, currentUser);
    }

    @GetMapping("/students/{studentId}/stats")
    @Operation(summary = "Get Student Stats by ID for Admin")
    @PreAuthorize("hasRole('ADMIN')")
    public StudentStatsResponse getStudentStatsById(
            @PathVariable Long studentId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return studentDashboardService.getStatsByStudentId(studentId, currentUser);
    }

    @GetMapping("/students/{studentId}/courses/{courseId}/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get Student Stats in a Specific Course for Admin")
    public StudentCourseStatsResponse getStudentCourseStatsById(
            @PathVariable Long studentId,
            @PathVariable Long courseId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return studentDashboardService.getCourseStatsByStudentId(studentId, courseId, currentUser);
    }

    @GetMapping("/courses/{courseId}/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get Course Stats by ID for Admin")
    public InstructorCourseStatsResponse getCourseStatsForAdmin(
            @PathVariable Long courseId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return instructorStatsService.getCourseStatsForAdmin(courseId, currentUser);
    }

}