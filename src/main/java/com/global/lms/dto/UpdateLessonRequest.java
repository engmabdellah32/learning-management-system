package com.global.lms.dto;

import com.global.lms.entity.LessonContentType;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateLessonRequest {

    @Size(max = 180, message = "Lesson title must not exceed 180 characters")
    private String title;

    private LessonContentType contentType;

    private String textContent;

    @Size(max = 500, message = "Video URL must not exceed 500 characters")
    private String videoUrl;

    @Size(max = 500, message = "PDF URL must not exceed 500 characters")
    private String pdfUrl;
}