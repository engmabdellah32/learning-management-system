package com.global.lms.dto;

import com.global.lms.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateUserRequest {

    @Size(max = 120, message = "Full name must not exceed 120 characters")
    private String fullName;

    @Email(message = "Email is invalid.")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    private Role role;

    private Boolean active;
}