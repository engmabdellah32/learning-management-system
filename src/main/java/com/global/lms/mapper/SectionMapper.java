package com.global.lms.mapper;

import com.global.lms.dto.CreateSectionRequest;
import com.global.lms.dto.SectionResponse;
import com.global.lms.entity.Section;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SectionMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderIndex", ignore = true)
    @Mapping(target = "course", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "lessons", ignore = true)
    Section toEntity(CreateSectionRequest request);

    @Mapping(target = "courseId", source = "course.id")
    SectionResponse toResponse(Section section);
}