package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "totalSections",
        "totalLessons",
        "totalEnrollments",
        "totalLessonCompletions",
        "completedCourses"
})
public class LearningStatsResponse {

    private long totalSections;

    private long totalLessons;

    private long totalEnrollments;

    private long totalLessonCompletions;

    private long completedCourses;
}