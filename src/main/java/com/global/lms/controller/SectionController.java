package com.global.lms.controller;

import com.global.lms.dto.*;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.SectionService;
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
@Tag(name = "Sections", description = "Sections Management APIs")
public class SectionController {

    private final SectionService sectionService;

    @PostMapping("/courses/{courseId}/sections")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Create a Section")
    public SectionResponse createSection(@PathVariable Long courseId,
                                         @RequestBody @Valid CreateSectionRequest request,
                                         @AuthenticationPrincipal CustomUserDetails currentUser) {
        return sectionService.createSection(courseId, request, currentUser);
    }

    @GetMapping("/courses/{courseId}/sections")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    @Operation(summary = "Get Sections by Course ID")
    public List<SectionResponse> getSectionsByCourseId(@PathVariable Long courseId,
                                                       @AuthenticationPrincipal CustomUserDetails currentUser) {
        return sectionService.getSectionsByCourseId(courseId, currentUser);
    }

    @GetMapping("/sections/{sectionId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    @Operation(summary = "Get a Section by its ID")
    public SectionResponse getSectionById(@PathVariable Long sectionId,
                                          @AuthenticationPrincipal CustomUserDetails currentUser) {
        return sectionService.getSectionById(sectionId, currentUser);
    }

    @PatchMapping("/sections/{sectionId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Update Section Details")
    public SectionResponse updateSection(@PathVariable Long sectionId,
                                         @RequestBody @Valid UpdateSectionRequest request,
                                         @AuthenticationPrincipal CustomUserDetails currentUser) {
        return sectionService.updateSection(sectionId, request, currentUser);
    }

    @DeleteMapping("/sections/{sectionId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Delete Section")
    public MessageResponse deleteSection(@PathVariable Long sectionId,
                                         @AuthenticationPrincipal CustomUserDetails currentUser) {
        return sectionService.deleteSection(sectionId, currentUser);
    }

    @PatchMapping("/courses/{courseId}/sections/reorder")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @Operation(summary = "Reorder Sections in a Course")
    public List<SectionResponse> reorderSections(@PathVariable Long courseId,
                                                 @RequestBody @Valid ReorderSectionsRequest request,
                                                 @AuthenticationPrincipal CustomUserDetails currentUser) {
        return sectionService.reorderSections(courseId, request, currentUser);
    }
}