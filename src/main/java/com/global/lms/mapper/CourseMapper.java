package com.global.lms.mapper;

import com.global.lms.dto.CourseResponse;
import com.global.lms.dto.CreateCourseRequest;
import com.global.lms.entity.Course;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = UserMapper.class)
public interface CourseMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "instructor", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Course toEntity(CreateCourseRequest request);

    CourseResponse toResponse(Course course);
}