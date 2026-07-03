package com.global.lms.controller;

import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.auth.AuthResponse;
import com.global.lms.dto.auth.LoginRequest;
import com.global.lms.dto.auth.RefreshTokenRequest;
import com.global.lms.dto.auth.RegisterRequest;
import com.global.lms.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication APIs")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register New User")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse register(@RequestBody @Valid RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Login User and Get JWT Tokens")
    public AuthResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh Access Token Using Refresh Token")
    public AuthResponse refresh(@RequestBody @Valid RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout User and Invalidate Tokens")
    public MessageResponse logout(@RequestBody @Valid RefreshTokenRequest request) {
        return authService.logout(request);
    }
}