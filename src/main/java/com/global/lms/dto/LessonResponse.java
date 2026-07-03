package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.global.lms.entity.LessonContentType;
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
        "contentType",
        "textContent",
        "videoUrl",
        "pdfUrl",
        "orderIndex",
        "sectionId",
        "courseId",
        "completed",
        "completedAt",
        "locked",
        "lockReason",
        "createdAt",
        "updatedAt"
})
public class LessonResponse {

    private Long id;
    private String title;
    private LessonContentType contentType;
    private String textContent;
    private String videoUrl;
    private String pdfUrl;
    private Integer orderIndex;
    private Long sectionId;
    private Long courseId;
    private Boolean completed;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;
    private Boolean locked;
    private String lockReason;
}