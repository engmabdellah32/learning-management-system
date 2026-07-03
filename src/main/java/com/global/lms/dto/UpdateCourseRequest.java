package com.global.lms.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateCourseRequest {

    @Size(max = 200, message = "Course title must not exceed 200 characters")
    private String title;

    @Size(max = 5000, message = "Course description must not exceed 5000 characters")
    private String description;
}