package com.global.lms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateCourseRequest {

    @NotBlank(message = "Course title is required")
    @Size(max = 200, message = "Course title must not exceed 200 characters")
    private String title;

    @NotBlank(message = "Course description is required")
    @Size(max = 5000, message = "Course description must not exceed 5000 characters")
    private String description;

    @Positive(message = "Instructor id must be greater than 0")
    private Long instructorId;
}