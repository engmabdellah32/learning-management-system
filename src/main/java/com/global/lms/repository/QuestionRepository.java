package com.global.lms.repository;

import com.global.lms.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findByQuizIdOrderByOrderIndexAsc(Long quizId);

    boolean existsByQuizIdAndOrderIndex(Long quizId, Integer orderIndex);

    long countByQuizId(Long quizId);
}