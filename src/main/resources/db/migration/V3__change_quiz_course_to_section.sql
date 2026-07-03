DELETE FROM submission_answers;
DELETE FROM quiz_submissions;
DELETE FROM choices;
DELETE FROM questions;
DELETE FROM quizzes;

ALTER TABLE quizzes
    DROP FOREIGN KEY fk_quiz_course;

ALTER TABLE quizzes
    DROP INDEX course_id;

ALTER TABLE quizzes
    CHANGE COLUMN course_id section_id BIGINT NOT NULL;

ALTER TABLE quizzes
    ADD CONSTRAINT fk_quiz_section
        FOREIGN KEY (section_id) REFERENCES sections(id);

ALTER TABLE quizzes
    ADD CONSTRAINT uq_quiz_section UNIQUE (section_id);