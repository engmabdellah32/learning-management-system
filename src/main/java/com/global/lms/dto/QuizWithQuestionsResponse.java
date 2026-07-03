package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "quiz",
        "questions"
})
public class QuizWithQuestionsResponse {

    private QuizResponse quiz;

    private List<QuestionResponse> questions;
}