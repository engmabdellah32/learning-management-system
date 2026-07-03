package com.global.lms.service;

import com.global.lms.TestDataFactory;
import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CourseWorkflowServiceTest {

    private final CourseWorkflowService courseWorkflowService =
            new CourseWorkflowService();

    @Test
    void moveCourseToDraftIfPublished_shouldMovePublishedCourseToDraft() {
        // arrange
        User instructor = TestDataFactory.user(1L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.PUBLISHED, instructor);

        assertThat(course.getUpdatedAt()).isNull();

        // act
        courseWorkflowService.moveCourseToDraftIfPublished(course);

        // assert
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void moveCourseToDraftIfPublished_shouldNotChangeDraftCourse() {
        // arrange
        User instructor = TestDataFactory.user(1L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);

        // act
        courseWorkflowService.moveCourseToDraftIfPublished(course);

        // assert
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getUpdatedAt()).isNull();
    }

    @Test
    void moveCourseToDraftIfPublished_shouldNotChangeArchivedCourse() {
        // arrange
        User instructor = TestDataFactory.user(1L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.ARCHIVED, instructor);

        // act
        courseWorkflowService.moveCourseToDraftIfPublished(course);

        // assert
        assertThat(course.getStatus()).isEqualTo(CourseStatus.ARCHIVED);
        assertThat(course.getUpdatedAt()).isNull();
    }

    @Test
    void moveCourseToDraftIfPublishedOrArchived_shouldMovePublishedCourseToDraft() {
        // arrange
        User instructor = TestDataFactory.user(1L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.PUBLISHED, instructor);

        // act
        courseWorkflowService.moveCourseToDraftIfPublishedOrArchived(course);

        // assert
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void moveCourseToDraftIfPublishedOrArchived_shouldMoveArchivedCourseToDraft() {
        // arrange
        User instructor = TestDataFactory.user(1L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.ARCHIVED, instructor);

        // act
        courseWorkflowService.moveCourseToDraftIfPublishedOrArchived(course);

        // assert
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getUpdatedAt()).isNotNull();
    }

    @Test
    void moveCourseToDraftIfPublishedOrArchived_shouldNotChangeDraftCourse() {
        // arrange
        User instructor = TestDataFactory.user(1L, Role.INSTRUCTOR);
        Course course = TestDataFactory.course(10L, CourseStatus.DRAFT, instructor);

        // act
        courseWorkflowService.moveCourseToDraftIfPublishedOrArchived(course);

        // assert
        assertThat(course.getStatus()).isEqualTo(CourseStatus.DRAFT);
        assertThat(course.getUpdatedAt()).isNull();
    }
}