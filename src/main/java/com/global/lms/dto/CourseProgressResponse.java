package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "courseId",
        "studentId",
        "completedLessonsCount",
        "totalLessonsCount",
        "progressPercentage",
        "completed"
})
public class CourseProgressResponse {

    private Long courseId;

    private Long studentId;

    private int completedLessonsCount;

    private int totalLessonsCount;

    private BigDecimal progressPercentage;

    private boolean completed;
}