package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "submissionId",
        "studentId",
        "studentName",
        "attemptNumber",
        "score",
        "passed",
        "submittedAt"
})
public class InstructorQuizSubmissionResponse {

    private Long submissionId;

    private Long studentId;

    private String studentName;

    private Integer attemptNumber;

    private Integer score;

    private boolean passed;

    private LocalDateTime submittedAt;
}