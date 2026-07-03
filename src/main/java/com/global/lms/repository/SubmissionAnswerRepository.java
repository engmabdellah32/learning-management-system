package com.global.lms.repository;

import com.global.lms.entity.SubmissionAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SubmissionAnswerRepository extends JpaRepository<SubmissionAnswer, Long> {

    List<SubmissionAnswer> findBySubmissionId(Long submissionId);

    void deleteBySubmissionIdIn(List<Long> submissionIds);
}
