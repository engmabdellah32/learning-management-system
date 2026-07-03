package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.global.lms.entity.CourseStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "id",
        "title",
        "description",
        "status",
        "instructor",
        "averageRating",
        "reviewCount",
        "createdAt",
        "updatedAt"
})
public class CourseResponse {

    private Long id;

    private String title;

    private String description;

    private CourseStatus status;

    private InstructorSummary instructor;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private BigDecimal averageRating;

    private Integer reviewCount;
}