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
        "title",
        "orderIndex",
        "lessons"
})
public class SectionWithLessonsResponse {

    private Long id;
    private String title;
    private Integer orderIndex;
    private List<LessonResponse> lessons;
}