package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.global.lms.entity.CourseStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "instructorId",
        "instructorName",
        "courseId",
        "courseTitle",
        "status",
        "enrollments",
        "sections",
        "lessons",
        "quizzes",
        "quizSubmissions",
        "passedQuizSubmissions",
        "failedQuizSubmissions",
        "quizPassRate",
        "reviews",
        "averageRating"
})
public class InstructorCourseStatsResponse {

    private Long instructorId;
    private String instructorName;
    private Long courseId;
    private String courseTitle;
    private CourseStatus status;
    private long enrollments;
    private long sections;
    private long lessons;
    private long quizzes;
    private long quizSubmissions;
    private long passedQuizSubmissions;
    private long failedQuizSubmissions;
    private BigDecimal quizPassRate;
    private long reviews;
    private BigDecimal averageRating;
}