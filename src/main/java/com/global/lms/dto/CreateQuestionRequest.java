package com.global.lms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CreateQuestionRequest {

    @NotBlank(message = "Question content is required")
    private String content;

    @NotNull(message = "Order index is required")
    @Min(value = 1, message = "Order index must be at least 1")
    private Integer orderIndex;

    @NotEmpty(message = "Choices are required")
    @Size(min = 2, message = "At least 2 choices are required")
    private List<@Valid ChoiceRequest> choices;
}