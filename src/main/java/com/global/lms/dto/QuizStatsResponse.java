package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "totalQuizzes",
        "totalQuestions",
        "totalChoices",
        "totalQuizSubmissions",
        "passedQuizSubmissions",
        "failedQuizSubmissions",
        "quizPassRate"
})
public class QuizStatsResponse {

    private long totalQuizzes;

    private long totalQuestions;

    private long totalChoices;

    private long totalQuizSubmissions;

    private long passedQuizSubmissions;

    private long failedQuizSubmissions;

    private BigDecimal quizPassRate;
}