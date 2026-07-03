package com.global.lms.controller;

import com.global.lms.dto.InstructorCourseStatsResponse;
import com.global.lms.dto.InstructorStatsResponse;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.InstructorStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/instructor")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Instructor Dashboard", description = "Instructor Stats Dashboard APIs")
public class InstructorController {

    private final InstructorStatsService instructorStatsService;

    @GetMapping("/stats")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Get My Stats as an Instructor")
    public InstructorStatsResponse getMyStats(@AuthenticationPrincipal CustomUserDetails currentUser) {
        return instructorStatsService.getMyStats(currentUser);
    }

    @GetMapping("/courses/{courseId}/stats")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Get My Course Stats as an Instructor")
    public InstructorCourseStatsResponse getCourseStats(
            @PathVariable Long courseId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return instructorStatsService.getCourseStats(courseId, currentUser);
    }
}