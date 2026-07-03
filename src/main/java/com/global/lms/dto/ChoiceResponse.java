package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "id",
        "text",
        "isCorrect"
})
public class ChoiceResponse {

    private Long id;

    private String text;

    private Boolean isCorrect;
}