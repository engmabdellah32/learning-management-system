package com.global.lms.service;

import com.global.lms.entity.Course;
import com.global.lms.entity.Quiz;
import com.global.lms.entity.Section;
import com.global.lms.exception.BadRequestException;
import com.global.lms.repository.QuestionRepository;
import com.global.lms.repository.QuizRepository;
import com.global.lms.repository.QuizSubmissionRepository;
import com.global.lms.repository.SectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProgressionService {

    public static final String PREVIOUS_SECTION_QUIZ_REQUIRED_MESSAGE =
            "You must pass the previous section quiz before continuing to this section";

    private final SectionRepository sectionRepository;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;

    public boolean isSectionLockedForStudent(Section section, Long studentId) {
        if (section.getOrderIndex() == null || section.getOrderIndex() <= 1) {
            return false;
        }

        Course course = section.getCourse();

        Section previousSection = sectionRepository
                .findByCourseIdAndOrderIndex(course.getId(), section.getOrderIndex() - 1)
                .orElse(null);

        if (previousSection == null) {
            return false;
        }

        Optional<Quiz> previousSectionQuiz = quizRepository.findBySectionId(previousSection.getId());

        if (previousSectionQuiz.isEmpty()) {
            return false;
        }

        Quiz quiz = previousSectionQuiz.get();

        if (questionRepository.countByQuizId(quiz.getId()) == 0) {
            return true;
        }

        return !quizSubmissionRepository.existsByStudentIdAndQuizIdAndPassedTrue(studentId, quiz.getId());
    }

    public String getSectionLockReason(Section section, Long studentId) {
        return isSectionLockedForStudent(section, studentId)
                ? PREVIOUS_SECTION_QUIZ_REQUIRED_MESSAGE
                : null;
    }

    public void validateSectionUnlockedForStudent(Section section, Long studentId) {
        if (isSectionLockedForStudent(section, studentId)) {
            throw new BadRequestException(PREVIOUS_SECTION_QUIZ_REQUIRED_MESSAGE);
        }
    }
}