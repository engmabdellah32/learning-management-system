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
        "id",
        "title",
        "orderIndex",
        "courseId",
        "createdAt",
        "updatedAt"
})
public class SectionResponse {

    private Long id;
    private String title;
    private Integer orderIndex;
    private Long courseId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}