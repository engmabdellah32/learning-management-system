package com.global.lms.service;

import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CourseWorkflowService {

    public void moveCourseToDraftIfPublished(Course course) {
        if (course.getStatus() == CourseStatus.PUBLISHED) {
            course.setStatus(CourseStatus.DRAFT);
            course.setUpdatedAt(LocalDateTime.now());
        }
    }

    public void moveCourseToDraftIfPublishedOrArchived(Course course) {
        if (course.getStatus() == CourseStatus.PUBLISHED ||
                course.getStatus() == CourseStatus.ARCHIVED) {
            course.setStatus(CourseStatus.DRAFT);
            course.setUpdatedAt(LocalDateTime.now());
        }
    }
}