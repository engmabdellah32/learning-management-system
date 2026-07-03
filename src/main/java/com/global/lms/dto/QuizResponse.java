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
        "sectionId",
        "sectionTitle",
        "courseId",
        "title",
        "description",
        "passingScore",
        "maxAttempts",
        "createdAt",
        "updatedAt"
})
public class QuizResponse {

    private Long id;

    private Long sectionId;

    private String sectionTitle;

    private Long courseId;

    private String title;

    private String description;

    private Integer passingScore;

    private Integer maxAttempts;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}