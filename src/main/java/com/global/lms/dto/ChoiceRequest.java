package com.global.lms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ChoiceRequest {

    @NotBlank(message = "Choice text is required")
    private String text;

    private boolean correct;
}