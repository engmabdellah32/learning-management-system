package com.global.lms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class SubmitQuizRequest {

    @NotEmpty(message = "Answers are required")
    private List<@Valid SubmitAnswerRequest> answers;
}