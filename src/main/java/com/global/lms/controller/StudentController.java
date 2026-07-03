package com.global.lms.controller;

import com.global.lms.dto.StudentCourseStatsResponse;
import com.global.lms.dto.StudentStatsResponse;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.StudentDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/student")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Instructor Dashboard", description = "Instructor Stats Dashboard APIs")
public class StudentController {

    private final StudentDashboardService studentDashboardService;

    @GetMapping("/stats")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get my Stats as a Student")
    public StudentStatsResponse getMyStats(@AuthenticationPrincipal CustomUserDetails currentUser) {
        return studentDashboardService.getMyStats(currentUser);
    }

    @GetMapping("/courses/{courseId}/stats")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get my Course Stats as a Student")
    public StudentCourseStatsResponse getMyCourseStats(
            @PathVariable Long courseId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return studentDashboardService.getMyCourseStats(courseId, currentUser);
    }
}