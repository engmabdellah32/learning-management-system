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
        "id",
        "courseId",
        "studentId",
        "studentName",
        "rating",
        "comment",
        "createdAt",
        "updatedAt"
})
public class ReviewResponse {

    private Long id;

    private Long courseId;

    private Long studentId;

    private String studentName;

    private Integer rating;

    private String comment;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}