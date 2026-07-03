package com.global.lms;

import com.global.lms.entity.*;
import com.global.lms.security.CustomUserDetails;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static User user(Long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setFullName(role.name() + " User");
        user.setEmail(role.name().toLowerCase() + id + "@test.com");
        user.setPassword("password");
        user.setRole(role);
        user.setActive(true);
        return user;
    }

    public static CustomUserDetails currentUser(Long id, Role role) {
        return new CustomUserDetails(user(id, role));
    }

    public static Course course(Long id, CourseStatus status, User instructor) {
        Course course = new Course();
        course.setId(id);
        course.setTitle("Spring Boot Course");
        course.setDescription("Course description");
        course.setStatus(status);
        course.setInstructor(instructor);
        return course;
    }

    public static Section section(Long id, Course course) {
        Section section = new Section();
        section.setId(id);
        section.setTitle("Section " + id);
        section.setOrderIndex(1);
        section.setCourse(course);
        return section;
    }

    public static Lesson lesson(Long id, Section section) {
        Lesson lesson = new Lesson();
        lesson.setId(id);
        lesson.setTitle("Lesson " + id);
        lesson.setOrderIndex(1);
        lesson.setContentType(LessonContentType.TEXT);
        lesson.setTextContent("Lesson content");
        lesson.setSection(section);
        return lesson;
    }

    public static Quiz quiz(Long id, Section section) {
        Quiz quiz = new Quiz();
        quiz.setId(id);
        quiz.setSection(section);
        quiz.setTitle("Quiz " + id);
        quiz.setDescription("Quiz description");
        quiz.setPassingScore(60);
        quiz.setMaxAttempts(3);
        return quiz;
    }

    public static Question question(Long id, Quiz quiz, int orderIndex) {
        Question question = new Question();
        question.setId(id);
        question.setQuiz(quiz);
        question.setContent("Question " + id);
        question.setOrderIndex(orderIndex);
        return question;
    }

    public static Choice choice(Long id, Question question, boolean correct) {
        Choice choice = new Choice();
        choice.setId(id);
        choice.setQuestion(question);
        choice.setText("Choice " + id);
        choice.setCorrect(correct);
        return choice;
    }

    public static Certificate certificate(Long id, User student, Course course) {
        Certificate certificate = new Certificate();
        certificate.setId(id);
        certificate.setStudent(student);
        certificate.setCourse(course);
        certificate.setCertificateCode("CERT-TESTCODE123456");
        certificate.setIssuedAt(LocalDateTime.now());
        return certificate;
    }

    public static CourseProgress courseProgress(User student, Course course) {
        CourseProgress progress = new CourseProgress();
        progress.setStudent(student);
        progress.setCourse(course);
        progress.setCompletedLessonsCount(0);
        progress.setTotalLessonsCount(0);
        progress.setProgressPercentage(BigDecimal.ZERO);
        progress.setCompleted(false);
        progress.setUpdatedAt(LocalDateTime.now());
        return progress;
    }

}