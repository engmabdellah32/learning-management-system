package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "quizId",
        "sectionId",
        "maxAttempts",
        "usedAttempts",
        "remainingAttempts",
        "bestScore",
        "passed"
})
public class MyQuizAttemptsResponse {

    private Long quizId;

    private Long sectionId;

    private Integer maxAttempts;

    private Integer usedAttempts;

    private Integer remainingAttempts;

    private Integer bestScore;

    private boolean passed;
}