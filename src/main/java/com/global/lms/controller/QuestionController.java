package com.global.lms.controller;

import com.global.lms.dto.CreateQuestionRequest;
import com.global.lms.dto.QuestionResponse;
import com.global.lms.dto.QuizWithQuestionsResponse;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.QuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Questions", description = "Questions Management APIs")
public class QuestionController {

    private final QuestionService questionService;

    @PostMapping("/quizzes/{quizId}/questions")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @Operation(summary = "Add a Question to a Quiz")
    public QuestionResponse addQuestion(@PathVariable Long quizId,
                                        @Valid @RequestBody CreateQuestionRequest request,
                                        @AuthenticationPrincipal CustomUserDetails currentUser) {
        return questionService.addQuestion(quizId, request, currentUser);
    }

    @GetMapping("/quizzes/{quizId}/questions")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Get a Quiz with its Questions for Management")
    public QuizWithQuestionsResponse getQuizWithQuestionsForManagement(@PathVariable Long quizId,
                                                          @AuthenticationPrincipal CustomUserDetails currentUser) {
        return questionService.getQuizWithQuestionsForManagement(quizId, currentUser);
    }

    @GetMapping("/sections/{sectionId}/quiz")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get a Quiz with its Questions for Student")
    public QuizWithQuestionsResponse getQuizForStudentBySectionId(
            @PathVariable Long sectionId,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return questionService.getQuizForStudentBySectionId(sectionId, currentUser);
    }
}