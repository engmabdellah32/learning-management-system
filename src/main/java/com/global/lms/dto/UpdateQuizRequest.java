package com.global.lms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateQuizRequest {

    @Size(max = 180, message = "Quiz title must not exceed 180 characters")
    private String title;

    @Size(max = 5000, message = "Quiz description must not exceed 5000 characters")
    private String description;

    @Min(value = 0, message = "Passing score must be at least 0")
    @Max(value = 100, message = "Passing score must not exceed 100")
    private Integer passingScore;

    @Min(value = 1, message = "Max attempts must be at least 1")
    private Integer maxAttempts;
}