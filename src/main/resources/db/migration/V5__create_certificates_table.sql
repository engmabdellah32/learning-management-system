CREATE TABLE certificates (
                              id BIGINT PRIMARY KEY AUTO_INCREMENT,
                              student_id BIGINT NOT NULL,
                              course_id BIGINT NOT NULL,
                              certificate_code VARCHAR(100) NOT NULL,
                              issued_at DATETIME NOT NULL,

                              CONSTRAINT fk_certificates_student
                                  FOREIGN KEY (student_id) REFERENCES users(id),

                              CONSTRAINT fk_certificates_course
                                  FOREIGN KEY (course_id) REFERENCES courses(id),

                              CONSTRAINT uq_certificates_student_course
                                  UNIQUE (student_id, course_id),

                              CONSTRAINT uq_certificates_code
                                  UNIQUE (certificate_code)
);