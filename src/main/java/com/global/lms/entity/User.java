package com.global.lms.entity;

import com.global.lms.base.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

    @Entity
    @Table(name = "users")
    @NoArgsConstructor
    @Getter
    @Setter
    public class User extends BaseEntity<Long> {

        @Column(nullable = false, length = 120)
        private String fullName;

        @Column(nullable = false, unique = true, length = 150)
        private String email;

        @Column(nullable = false)
        private String password;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 20)
        private Role role;

        @Column(nullable = false)
        private boolean active = true;

        @Column(nullable = false, updatable = false)
        private LocalDateTime createdAt;

        @Column(nullable = false)
        private LocalDateTime updatedAt;
    }

