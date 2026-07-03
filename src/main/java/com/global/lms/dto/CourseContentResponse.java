package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.global.lms.dto.SectionWithLessonsResponse;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonPropertyOrder({
        "courseId",
        "courseTitle",
        "nextLessonId",
        "sections"
})
public class CourseContentResponse {

    private Long courseId;

    private String courseTitle;

    private Long nextLessonId;

    private List<SectionWithLessonsResponse> sections;
}