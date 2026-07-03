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
        "id",
        "content",
        "orderIndex",
        "choices"
})
public class QuestionResponse {

    private Long id;

    private String content;

    private Integer orderIndex;

    private List<ChoiceResponse> choices;
}