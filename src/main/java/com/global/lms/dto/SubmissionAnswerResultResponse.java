package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "questionId",
        "selectedChoiceId",
        "correctChoiceId",
        "correct"
})
public class SubmissionAnswerResultResponse {

    private Long questionId;

    private Long selectedChoiceId;

    private Long correctChoiceId;

    private boolean correct;
}