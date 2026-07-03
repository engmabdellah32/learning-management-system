package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "enrollmentId",
        "enrolledAt",
        "accessible",
        "accessMessage",
        "course"
})
public class EnrolledCourseResponse {

    private Long enrollmentId;

    private LocalDateTime enrolledAt;

    private boolean accessible;

    private String accessMessage;

    private CourseResponse course;
}