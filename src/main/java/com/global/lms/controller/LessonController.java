package com.global.lms.controller;

import com.global.lms.dto.CreateLessonRequest;
import com.global.lms.dto.LessonResponse;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.ReorderLessonsRequest;
import com.global.lms.dto.UpdateLessonRequest;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.LessonCompletionService;
import com.global.lms.service.LessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Validated
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Lessons", description = "Lessons Management APIs")
public class LessonController {

    private final LessonService lessonService;
    private final LessonCompletionService lessonCompletionService;

    @PostMapping("/sections/{sectionId}/lessons")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Create a Lesson")
    public LessonResponse createLesson(@PathVariable Long sectionId,
                                       @RequestBody @Valid CreateLessonRequest request,
                                       @AuthenticationPrincipal CustomUserDetails currentUser) {
        return lessonService.createLesson(sectionId, request, currentUser);
    }

    @GetMapping("/sections/{sectionId}/lessons")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    @Operation(summary = "Get Lessons for a Section by its ID")
    public List<LessonResponse> getLessonsBySectionId(@PathVariable Long sectionId,
                                                      @AuthenticationPrincipal CustomUserDetails currentUser) {
        return lessonService.getLessonsBySectionId(sectionId, currentUser);
    }

    @GetMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    @Operation(summary = "Get a Lesson by its ID")
    public LessonResponse getLessonById(@PathVariable Long lessonId,
                                        @AuthenticationPrincipal CustomUserDetails currentUser) {
        return lessonService.getLessonById(lessonId, currentUser);
    }

    @PatchMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Update Lesson Details")
    public LessonResponse updateLesson(@PathVariable Long lessonId,
                                       @RequestBody @Valid UpdateLessonRequest request,
                                       @AuthenticationPrincipal CustomUserDetails currentUser) {
        return lessonService.updateLesson(lessonId, request, currentUser);
    }

    @DeleteMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Delete a Course")
    public MessageResponse deleteLesson(@PathVariable Long lessonId,
                                        @AuthenticationPrincipal CustomUserDetails currentUser) {
        return lessonService.deleteLesson(lessonId, currentUser);
    }

    @PatchMapping("/sections/{sectionId}/lessons/reorder")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Reorder Lessons in a Section")
    public List<LessonResponse> reorderLessons(@PathVariable Long sectionId,
                                               @RequestBody @Valid ReorderLessonsRequest request,
                                               @AuthenticationPrincipal CustomUserDetails currentUser) {
        return lessonService.reorderLessons(sectionId, request, currentUser);
    }

    @PostMapping("/lessons/{lessonId}/complete")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Complete a Lesson as a Student")
    public MessageResponse completeLesson(@PathVariable Long lessonId,
                                          @AuthenticationPrincipal CustomUserDetails currentUser) {
        return lessonCompletionService.completeLesson(lessonId, currentUser);
    }
}