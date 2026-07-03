package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "instructorId",
        "instructorName",
        "totalCourses",
        "publishedCourses",
        "draftCourses",
        "archivedCourses",
        "totalEnrollments",
        "totalSections",
        "totalLessons",
        "totalQuizzes",
        "totalQuizSubmissions",
        "passedQuizSubmissions",
        "failedQuizSubmissions",
        "quizPassRate",
        "totalReviews",
        "averageRating"
})
public class InstructorStatsResponse {

    private Long instructorId;
    private String instructorName;
    private long totalCourses;
    private long publishedCourses;
    private long draftCourses;
    private long archivedCourses;
    private long totalEnrollments;
    private long totalSections;
    private long totalLessons;
    private long totalQuizzes;
    private long totalQuizSubmissions;
    private long passedQuizSubmissions;
    private long failedQuizSubmissions;
    private BigDecimal quizPassRate;
    private long totalReviews;
    private BigDecimal averageRating;
}