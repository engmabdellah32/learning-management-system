package com.global.lms.service;

import com.global.lms.dto.MessageResponse;
import com.global.lms.dto.auth.AuthResponse;
import com.global.lms.dto.auth.LoginRequest;
import com.global.lms.dto.auth.RefreshTokenRequest;
import com.global.lms.dto.auth.RegisterRequest;
import com.global.lms.entity.RefreshToken;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.DuplicateResourceException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.UserMapper;
import com.global.lms.repository.UserRepository;
import com.global.lms.security.CustomUserDetails;
import com.global.lms.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import static java.time.LocalDateTime.now;

@Service
@Transactional
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public MessageResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }

        User user = userMapper.toEntity(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.STUDENT);
        user.setCreatedAt(now());
        user.setUpdatedAt(now());
        user.setActive(true);

        userRepository.save(user);

        return new MessageResponse("Registered successfully");
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmailAndActiveTrue(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        refreshTokenService.revokeAllUserTokens(user);

        CustomUserDetails userDetails = new CustomUserDetails(user);
        String accessToken = jwtService.generateAccessToken(userDetails);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        return new AuthResponse(accessToken, refreshToken.getToken(), "Bearer");
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken refreshToken = refreshTokenService.verifyRefreshToken(request.getRefreshToken());
        User user = refreshToken.getUser();

        CustomUserDetails userDetails = new CustomUserDetails(user);
        String newAccessToken = jwtService.generateAccessToken(userDetails);

        return new AuthResponse(newAccessToken, refreshToken.getToken(), "Bearer");
    }
    public MessageResponse logout(RefreshTokenRequest request) {
        refreshTokenService.revokeToken(request.getRefreshToken());
        return new MessageResponse("Logged out successfully");
    }
}