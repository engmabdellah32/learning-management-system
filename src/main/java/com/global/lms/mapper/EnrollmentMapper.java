package com.global.lms.mapper;

import com.global.lms.dto.CourseResponse;
import com.global.lms.dto.EnrolledCourseResponse;
import com.global.lms.entity.Enrollment;
import org.springframework.stereotype.Component;

@Component
public class EnrollmentMapper {

    public EnrolledCourseResponse toEnrolledCourseResponse(Enrollment enrollment,
                                                           CourseResponse courseResponse,
                                                           boolean accessible,
                                                           String accessMessage) {
        EnrolledCourseResponse response = new EnrolledCourseResponse();
        response.setEnrollmentId(enrollment.getId());
        response.setEnrolledAt(enrollment.getEnrolledAt());
        response.setAccessible(accessible);
        response.setAccessMessage(accessMessage);
        response.setCourse(courseResponse);
        return response;
    }
}