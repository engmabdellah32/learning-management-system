package com.global.lms.entity;

import com.global.lms.base.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(name = "quizzes")
public class Quiz extends BaseEntity<Long> {

    @OneToOne
    @JoinColumn(name = "section_id", nullable = false, unique = true)
    private Section section;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "passing_score", nullable = false)
    private Integer passingScore;

    @Column(name = "max_attempts", nullable = false)
    private Integer maxAttempts;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;
}