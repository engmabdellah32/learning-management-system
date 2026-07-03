package com.global.lms.mapper;

import com.global.lms.dto.QuizResponse;
import com.global.lms.entity.Quiz;
import org.springframework.stereotype.Component;

@Component
public class QuizMapper {

    public QuizResponse toResponse(Quiz quiz) {
        QuizResponse response = new QuizResponse();
        response.setId(quiz.getId());
        response.setSectionId(quiz.getSection().getId());
        response.setSectionTitle(quiz.getSection().getTitle());
        response.setCourseId(quiz.getSection().getCourse().getId());
        response.setTitle(quiz.getTitle());
        response.setDescription(quiz.getDescription());
        response.setPassingScore(quiz.getPassingScore());
        response.setMaxAttempts(quiz.getMaxAttempts());
        response.setCreatedAt(quiz.getCreatedAt());
        response.setUpdatedAt(quiz.getUpdatedAt());
        return response;
    }
}