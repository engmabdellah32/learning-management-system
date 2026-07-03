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
        "attemptNumber",
        "score",
        "passed",
        "submittedAt",
        "answers"
})
public class MyQuizSubmissionResponse {

    private Long submissionId;

    private Integer attemptNumber;

    private Integer score;

    private boolean passed;

    private LocalDateTime submittedAt;

    private List<SubmissionAnswerResultResponse> answers;
}