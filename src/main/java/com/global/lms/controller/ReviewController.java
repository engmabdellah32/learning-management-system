package com.global.lms.controller;

import com.global.lms.dto.CreateReviewRequest;
import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.PagedResponse;
import com.global.lms.dto.ReviewResponse;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Validated
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Reviews", description = "Reviews Management APIs")
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/courses/{courseId}/reviews")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Create a Review")
    public ReviewResponse createReview(@PathVariable Long courseId,
                                       @Valid @RequestBody CreateReviewRequest request,
                                       @AuthenticationPrincipal CustomUserDetails currentUser) {
        return reviewService.createReview(courseId, request, currentUser);
    }

    @GetMapping("/courses/{courseId}/reviews")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR', 'STUDENT')")
    @Operation(summary = "Get Course Reviews")
    public PagedResponse<ReviewResponse> getCourseReviews(
            @PathVariable Long courseId,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page must be greater than or equal to 0")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 100, message = "Size must not exceed 100")
            int size) {
        return reviewService.getCourseReviews(courseId, currentUser, page, size);
    }

    @DeleteMapping("/courses/{courseId}/reviews/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Delete My Review as a Student")
    public MessageResponse deleteMyReview(@PathVariable Long courseId,
                                          @AuthenticationPrincipal CustomUserDetails currentUser) {
        return reviewService.deleteMyReview(courseId, currentUser);
    }

    @DeleteMapping("/reviews/{reviewId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a Review as an Admin")
    public MessageResponse deleteReviewByAdmin(@PathVariable Long reviewId,
                                               @AuthenticationPrincipal CustomUserDetails currentUser) {
        return reviewService.deleteReviewByAdmin(reviewId, currentUser);
    }
}