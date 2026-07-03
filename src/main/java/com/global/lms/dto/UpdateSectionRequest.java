package com.global.lms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateSectionRequest {

    @Size(max = 150, message = "Section title must not exceed 150 characters")
    @NotBlank(message = "Title is required to update a section")
    private String title;
}