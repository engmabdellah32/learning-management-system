CREATE TABLE users (
                       id BIGINT PRIMARY KEY AUTO_INCREMENT,
                       full_name VARCHAR(120) NOT NULL,
                       email VARCHAR(150) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL,
                       role VARCHAR(20) NOT NULL,
                       active BOOLEAN NOT NULL DEFAULT TRUE,
                       created_at DATETIME NOT NULL,
                       updated_at DATETIME NOT NULL
);

CREATE TABLE refresh_tokens (
                                id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                user_id BIGINT NOT NULL,
                                token VARCHAR(255) NOT NULL UNIQUE,
                                expiry_date DATETIME NOT NULL,
                                revoked BOOLEAN NOT NULL DEFAULT FALSE,
                                created_at DATETIME NOT NULL,
                                CONSTRAINT fk_refresh_token_user
                                    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE courses (
                         id BIGINT PRIMARY KEY AUTO_INCREMENT,
                         title VARCHAR(200) NOT NULL,
                         description TEXT NOT NULL,
                         status VARCHAR(20) NOT NULL,
                         instructor_id BIGINT NOT NULL,
                         created_at DATETIME NOT NULL,
                         updated_at DATETIME NOT NULL,
                         CONSTRAINT fk_course_instructor
                             FOREIGN KEY (instructor_id) REFERENCES users(id)
);

CREATE TABLE sections (
                          id BIGINT PRIMARY KEY AUTO_INCREMENT,
                          title VARCHAR(150) NOT NULL,
                          order_index INT NOT NULL,
                          course_id BIGINT NOT NULL,
                          created_at DATETIME NOT NULL,
                          CONSTRAINT fk_section_course
                              FOREIGN KEY (course_id) REFERENCES courses(id),
                          CONSTRAINT uk_section_course_order
                              UNIQUE (course_id, order_index)
);

CREATE TABLE lessons (
                         id BIGINT PRIMARY KEY AUTO_INCREMENT,
                         title VARCHAR(180) NOT NULL,
                         content_type VARCHAR(20) NOT NULL,
                         text_content TEXT NULL,
                         video_url VARCHAR(500) NULL,
                         pdf_url VARCHAR(500) NULL,
                         order_index INT NOT NULL,
                         section_id BIGINT NOT NULL,
                         created_at DATETIME NOT NULL,
                         updated_at DATETIME NOT NULL,
                         CONSTRAINT fk_lesson_section
                             FOREIGN KEY (section_id) REFERENCES sections(id),
                         CONSTRAINT uk_lesson_section_order
                             UNIQUE (section_id, order_index)
);

CREATE TABLE enrollments (
                             id BIGINT PRIMARY KEY AUTO_INCREMENT,
                             student_id BIGINT NOT NULL,
                             course_id BIGINT NOT NULL,
                             enrolled_at DATETIME NOT NULL,
                             CONSTRAINT fk_enrollment_student
                                 FOREIGN KEY (student_id) REFERENCES users(id),
                             CONSTRAINT fk_enrollment_course
                                 FOREIGN KEY (course_id) REFERENCES courses(id),
                             CONSTRAINT uk_student_course_enrollment
                                 UNIQUE (student_id, course_id)
);

CREATE TABLE lesson_completions (
                                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                    student_id BIGINT NOT NULL,
                                    lesson_id BIGINT NOT NULL,
                                    completed_at DATETIME NOT NULL,
                                    CONSTRAINT fk_completion_student
                                        FOREIGN KEY (student_id) REFERENCES users(id),
                                    CONSTRAINT fk_completion_lesson
                                        FOREIGN KEY (lesson_id) REFERENCES lessons(id),
                                    CONSTRAINT uk_student_lesson_completion
                                        UNIQUE (student_id, lesson_id)
);

CREATE TABLE course_progress (
                                 id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                 student_id BIGINT NOT NULL,
                                 course_id BIGINT NOT NULL,
                                 completed_lessons_count INT NOT NULL DEFAULT 0,
                                 total_lessons_count INT NOT NULL DEFAULT 0,
                                 progress_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00,
                                 completed BOOLEAN NOT NULL DEFAULT FALSE,
                                 updated_at DATETIME NOT NULL,
                                 CONSTRAINT fk_progress_student
                                     FOREIGN KEY (student_id) REFERENCES users(id),
                                 CONSTRAINT fk_progress_course
                                     FOREIGN KEY (course_id) REFERENCES courses(id),
                                 CONSTRAINT uk_student_course_progress
                                     UNIQUE (student_id, course_id)
);

CREATE TABLE quizzes (
                         id BIGINT PRIMARY KEY AUTO_INCREMENT,
                         course_id BIGINT NOT NULL UNIQUE,
                         title VARCHAR(180) NOT NULL,
                         description TEXT NULL,
                         passing_score INT NOT NULL,
                         max_attempts INT NOT NULL,
                         created_at DATETIME NOT NULL,
                         updated_at DATETIME NOT NULL,
                         CONSTRAINT fk_quiz_course
                             FOREIGN KEY (course_id) REFERENCES courses(id)
);

CREATE TABLE questions (
                           id BIGINT PRIMARY KEY AUTO_INCREMENT,
                           quiz_id BIGINT NOT NULL,
                           content TEXT NOT NULL,
                           order_index INT NOT NULL,
                           CONSTRAINT fk_question_quiz
                               FOREIGN KEY (quiz_id) REFERENCES quizzes(id),
                           CONSTRAINT uk_question_quiz_order
                               UNIQUE (quiz_id, order_index)
);

CREATE TABLE choices (
                         id BIGINT PRIMARY KEY AUTO_INCREMENT,
                         question_id BIGINT NOT NULL,
                         text TEXT NOT NULL,
                         correct BOOLEAN NOT NULL DEFAULT FALSE,
                         CONSTRAINT fk_choice_question
                             FOREIGN KEY (question_id) REFERENCES questions(id)
);

CREATE TABLE quiz_submissions (
                                  id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                  student_id BIGINT NOT NULL,
                                  quiz_id BIGINT NOT NULL,
                                  attempt_number INT NOT NULL,
                                  score INT NOT NULL,
                                  passed BOOLEAN NOT NULL DEFAULT FALSE,
                                  submitted_at DATETIME NOT NULL,
                                  CONSTRAINT fk_submission_student
                                      FOREIGN KEY (student_id) REFERENCES users(id),
                                  CONSTRAINT fk_submission_quiz
                                      FOREIGN KEY (quiz_id) REFERENCES quizzes(id),
                                  CONSTRAINT uk_student_quiz_attempt
                                      UNIQUE (student_id, quiz_id, attempt_number)
);

CREATE TABLE submission_answers (
                                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                    submission_id BIGINT NOT NULL,
                                    question_id BIGINT NOT NULL,
                                    selected_choice_id BIGINT NOT NULL,
                                    correct BOOLEAN NOT NULL DEFAULT FALSE,
                                    CONSTRAINT fk_submission_answer_submission
                                        FOREIGN KEY (submission_id) REFERENCES quiz_submissions(id),
                                    CONSTRAINT fk_submission_answer_question
                                        FOREIGN KEY (question_id) REFERENCES questions(id),
                                    CONSTRAINT fk_submission_answer_choice
                                        FOREIGN KEY (selected_choice_id) REFERENCES choices(id),
                                    CONSTRAINT uk_submission_question
                                        UNIQUE (submission_id, question_id)
);

CREATE TABLE reviews (
                         id BIGINT PRIMARY KEY AUTO_INCREMENT,
                         student_id BIGINT NOT NULL,
                         course_id BIGINT NOT NULL,
                         rating INT NOT NULL,
                         comment TEXT NULL,
                         created_at DATETIME NOT NULL,
                         updated_at DATETIME NOT NULL,
                         CONSTRAINT fk_review_student
                             FOREIGN KEY (student_id) REFERENCES users(id),
                         CONSTRAINT fk_review_course
                             FOREIGN KEY (course_id) REFERENCES courses(id),
                         CONSTRAINT uk_student_course_review
                             UNIQUE (student_id, course_id)
);

CREATE INDEX idx_courses_instructor_id ON courses(instructor_id);
CREATE INDEX idx_sections_course_id ON sections(course_id);
CREATE INDEX idx_lessons_section_id ON lessons(section_id);
CREATE INDEX idx_enrollments_student_id ON enrollments(student_id);
CREATE INDEX idx_enrollments_course_id ON enrollments(course_id);
CREATE INDEX idx_lesson_completions_student_id ON lesson_completions(student_id);
CREATE INDEX idx_quiz_submissions_student_id ON quiz_submissions(student_id);
CREATE INDEX idx_reviews_course_id ON reviews(course_id);

