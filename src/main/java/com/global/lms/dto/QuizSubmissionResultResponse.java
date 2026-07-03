package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "submissionId",
        "quizId",
        "attemptNumber",
        "score",
        "passingScore",
        "passed",
        "bestScore",
        "remainingAttempts",
        "submittedAt",
        "answers"
})
public class QuizSubmissionResultResponse {

    private Long submissionId;

    private Long quizId;

    private Integer attemptNumber;

    private Integer score;

    private Integer passingScore;

    private boolean passed;

    private Integer bestScore;

    private Integer remainingAttempts;

    private LocalDateTime submittedAt;

    private List<SubmissionAnswerResultResponse> answers;
}