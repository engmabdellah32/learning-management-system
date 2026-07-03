package com.global.lms.entity;

import com.global.lms.base.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(
        name = "questions",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"quiz_id", "order_index"})
        }
)
public class Question extends BaseEntity<Long> {


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;
}
