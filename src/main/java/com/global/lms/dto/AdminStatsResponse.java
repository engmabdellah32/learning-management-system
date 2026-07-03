package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "users",
        "courses",
        "learning",
        "quizzes",
        "reviews"
})
public class AdminStatsResponse {

    private UserStatsResponse users;

    private CourseStatsResponse courses;

    private LearningStatsResponse learning;

    private QuizStatsResponse quizzes;

    private ReviewStatsResponse reviews;
}