package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "studentId",
        "studentName",
        "totalEnrolledCourses",
        "completedCourses",
        "inProgressCourses",
        "averageProgress",
        "totalLessonCompletions",
        "totalQuizSubmissions",
        "passedQuizSubmissions",
        "failedQuizSubmissions",
        "reviewsCreated"
})
public class StudentStatsResponse {

    private Long studentId;

    private String studentName;

    private long totalEnrolledCourses;

    private long completedCourses;

    private long inProgressCourses;

    private BigDecimal averageProgress;

    private long totalLessonCompletions;

    private long totalQuizSubmissions;

    private long passedQuizSubmissions;

    private long failedQuizSubmissions;

    private long reviewsCreated;
}