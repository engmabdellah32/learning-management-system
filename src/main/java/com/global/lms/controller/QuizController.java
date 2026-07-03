package com.global.lms.controller;

import com.global.lms.dto.CreateQuizRequest;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.QuizResponse;
import com.global.lms.dto.UpdateQuizRequest;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.QuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Quizzes", description = "Quizzes Management APIs")
public class QuizController {

    private final QuizService quizService;

    @PostMapping("/sections/{sectionId}/quiz")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Create a Quiz")
    public QuizResponse createQuiz(@PathVariable Long sectionId,
                                   @Valid @RequestBody CreateQuizRequest request,
                                   @AuthenticationPrincipal CustomUserDetails currentUser) {
        return quizService.createQuiz(sectionId, request, currentUser);
    }

    @GetMapping("/sections/{sectionId}/quiz/manage")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    @Operation(summary = "Get a Quiz Metadata by its Section ID")
    public QuizResponse getQuizForManagementBySectionId(@PathVariable Long sectionId,
                                                      @AuthenticationPrincipal CustomUserDetails currentUser) {
        return quizService.getQuizForManagementBySectionId(sectionId, currentUser);
    }

    @GetMapping("/quizzes/{quizId}/manage")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    @Operation(summary = "Get a Quiz Metadata by its ID")
    public QuizResponse getQuizForManagement(@PathVariable Long quizId,
                                             @AuthenticationPrincipal CustomUserDetails currentUser) {
        return quizService.getQuizForManagement(quizId, currentUser);
    }

    @PatchMapping("/quizzes/{quizId}")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Update Quiz Details")
    public QuizResponse updateQuiz(@PathVariable Long quizId,
                                   @Valid @RequestBody UpdateQuizRequest request,
                                   @AuthenticationPrincipal CustomUserDetails currentUser) {
        return quizService.updateQuiz(quizId, request, currentUser);
    }

    @DeleteMapping("/quizzes/{quizId}")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Delete a Quiz")
    public MessageResponse deleteQuiz(@PathVariable Long quizId,
                                      @AuthenticationPrincipal CustomUserDetails currentUser) {
        return quizService.deleteQuiz(quizId, currentUser);
    }
}