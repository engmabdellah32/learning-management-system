package com.global.lms.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ReorderLessonsRequest {

    @NotEmpty(message = "Lesson ids list must not be empty")
    private List<@NotNull(message = "Lesson id must not be null") Long> lessonIds;
}