package com.global.lms.repository;

import com.global.lms.entity.CourseStatus;
import com.global.lms.entity.Enrollment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByCourseId(Long courseId);

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    long countByCourseId(Long courseId);

    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);

    @EntityGraph(attributePaths = {"course", "course.instructor"})
    @Query(value = """
            select e
            from Enrollment e
            join e.course c
            join c.instructor i
            where e.student.id = :studentId
              and (:status is null or c.status = :status)
              and (
                    :search is null
                    or lower(c.title) like lower(concat('%', :search, '%'))
                    or lower(c.description) like lower(concat('%', :search, '%'))
                    or lower(i.fullName) like lower(concat('%', :search, '%'))
              )
            """,
            countQuery = """
            select count(e)
            from Enrollment e
            join e.course c
            join c.instructor i
            where e.student.id = :studentId
              and (:status is null or c.status = :status)
              and (
                    :search is null
                    or lower(c.title) like lower(concat('%', :search, '%'))
                    or lower(c.description) like lower(concat('%', :search, '%'))
                    or lower(i.fullName) like lower(concat('%', :search, '%'))
              )
            """)
    Page<Enrollment> findStudentEnrollments(@Param("studentId") Long studentId,
                                            @Param("status") CourseStatus status,
                                            @Param("search") String search,
                                            Pageable pageable);

    long countByCourseInstructorId(Long instructorId);

    long countByStudentId(Long studentId);
}