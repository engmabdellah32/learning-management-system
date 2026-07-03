package com.global.lms.mapper;

import com.global.lms.dto.CreateLessonRequest;
import com.global.lms.dto.LessonResponse;
import com.global.lms.entity.Lesson;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LessonMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderIndex", ignore = true)
    @Mapping(target = "section", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Lesson toEntity(CreateLessonRequest request);

    @Mapping(target = "sectionId", source = "section.id")
    @Mapping(target = "courseId", source = "section.course.id")
    LessonResponse toResponse(Lesson lesson);
}