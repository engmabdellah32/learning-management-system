package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "totalCourses",
        "publishedCourses",
        "draftCourses",
        "archivedCourses"
})
public class CourseStatsResponse {

    private long totalCourses;

    private long publishedCourses;

    private long draftCourses;

    private long archivedCourses;
}