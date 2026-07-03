package com.global.lms.specification;

import com.global.lms.entity.Course;
import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.User;
import org.springframework.data.jpa.domain.Specification;

public class CourseSpecification {

    public static Specification<Course> hasStatus(CourseStatus status) {
        return (root, query, cb) ->
                cb.equal(root.get("status"), status);
    }

    public static Specification<Course> hasInstructor(User instructor) {
        return (root, query, cb) ->
                cb.equal(root.get("instructor"), instructor);
    }

    public static Specification<Course> publishedOnly() {
        return (root, query, cb) ->
                cb.equal(root.get("status"), CourseStatus.PUBLISHED);
    }

    public static Specification<Course> publishedOrOwnedBy(User instructor) {
        return (root, query, cb) ->
                cb.or(
                        cb.equal(root.get("status"), CourseStatus.PUBLISHED),
                        cb.equal(root.get("instructor"), instructor)
                );
    }

    public static Specification<Course> titleOrDescriptionOrInstructorNameContains(String search) {
        return (root, query, cb) -> {
            String pattern = "%" + search.toLowerCase() + "%";

            return cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern),
                    cb.like(cb.lower(root.get("instructor").get("fullName")), pattern)
            );
        };
    }
}