package com.global.lms.repository;

import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    Page<Course> findAllByInstructor(User instructor, Pageable pageable);

    Page<Course> findAllByInstructorAndStatus(User instructor, CourseStatus status, Pageable pageable);

    long countByStatus(CourseStatus status);

    long countByInstructorId(Long instructorId);

    long countByInstructorIdAndStatus(Long instructorId, CourseStatus status);

}


