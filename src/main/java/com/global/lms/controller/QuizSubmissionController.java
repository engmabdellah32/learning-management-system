package com.global.lms.controller;

import com.global.lms.dto.*;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.QuizSubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Quiz Submissions", description = "Quiz Submissions Management APIs")
public class QuizSubmissionController {

    private final QuizSubmissionService quizSubmissionService;

    @PostMapping("/sections/{sectionId}/quiz/submit")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Submit a Quiz by its Section ID")
    public QuizSubmissionResultResponse submitQuizBySectionId(
            @PathVariable Long sectionId,
            @Valid @RequestBody SubmitQuizRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return quizSubmissionService.submitQuizBySectionId(sectionId, request, currentUser);
    }

    @GetMapping("/sections/{sectionId}/quiz/attempts/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get my Quiz Attempts Metadata as a Student")
    public MyQuizAttemptsResponse getMyQuizAttempts(
            @PathVariable Long sectionId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return quizSubmissionService.getMyQuizAttempts(sectionId, currentUser);
    }

    @GetMapping("/sections/{sectionId}/quiz/submissions/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get my Quiz Submissions with Details as a Student")
    public List<MyQuizSubmissionResponse> getMySubmissions(
            @PathVariable Long sectionId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return quizSubmissionService.getMyQuizSubmissions(sectionId, currentUser);
    }

    @GetMapping("/quizzes/{quizId}/submissions")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @Operation(summary = "Get a Quiz Submissions with Details for an Instructor or Admin ")
    public PagedResponse<InstructorQuizSubmissionResponse> getQuizSubmissions(
            @PathVariable Long quizId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return quizSubmissionService.getQuizSubmissionsForInstructor(
                quizId, page, size, currentUser
        );
    }

    @PostMapping("/quizzes/{quizId}/students/{studentId}/attempts/reset")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    @Operation(summary = "Reset Student Quiz Attempts")
    public MessageResponse resetStudentQuizAttempts(@PathVariable Long quizId,
                                                    @PathVariable Long studentId,
                                                    @AuthenticationPrincipal CustomUserDetails currentUser) {
        return quizSubmissionService.resetStudentQuizAttempts(quizId, studentId, currentUser);
    }

}