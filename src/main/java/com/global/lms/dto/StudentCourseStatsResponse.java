package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.global.lms.entity.CourseStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "studentId",
        "studentName",
        "courseId",
        "courseTitle",
        "status",
        "totalLessons",
        "completedLessons",
        "totalQuizzes",
        "passedQuizzes",
        "progressPercentage",
        "completed",
        "nextLessonId"
})
public class StudentCourseStatsResponse {

    private Long studentId;

    private String studentName;

    private Long courseId;

    private String courseTitle;

    private CourseStatus status;

    private int totalLessons;

    private int completedLessons;

    private long totalQuizzes;

    private long passedQuizzes;

    private BigDecimal progressPercentage;

    private boolean completed;

    private Long nextLessonId;
}