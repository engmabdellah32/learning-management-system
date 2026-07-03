package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.global.lms.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@JsonPropertyOrder({
        "id",
        "fullName",
        "email",
        "role",
        "active",
        "createdAt",
        "updatedAt"
})
public class UserResponse {

    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}
