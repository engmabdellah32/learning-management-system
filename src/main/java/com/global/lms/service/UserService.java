package com.global.lms.service;

import com.global.lms.dto.*;
import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.exception.BadRequestException;
import com.global.lms.exception.DuplicateResourceException;
import com.global.lms.exception.ResourceNotFoundException;
import com.global.lms.mapper.UserMapper;
import com.global.lms.repository.UserRepository;
import com.global.lms.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;

import static java.time.LocalDateTime.now;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "fullName", "email", "role", "active", "createdAt", "updatedAt"
    );

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserResponse createUser(CreateUserRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("Email already exists");
        }

        User user = userMapper.toEntity(request);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setCreatedAt(now());
        user.setUpdatedAt(now());
        user.setActive(request.getActive() != null ? request.getActive() : true);

        User saved = userRepository.save(user);
        return userMapper.toResponse(saved);
    }

    public PagedResponse<UserResponse> findUsers(Boolean active, Role role, int page, int size, String sortBy, String sortDir) {
        validateSortBy(sortBy);

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<User> usersPage;

        if (active != null && role != null) {
            usersPage = userRepository.findAllByActiveAndRole(active, role, pageable);
        } else if (active != null) {
            usersPage = userRepository.findAllByActive(active, pageable);
        } else if (role != null) {
            usersPage = userRepository.findAllByRole(role, pageable);
        } else {
            usersPage = userRepository.findAll(pageable);
        }

        return new PagedResponse<>(
                usersPage.getContent().stream().map(userMapper::toResponse).toList(),
                usersPage.getNumber(),
                usersPage.getSize(),
                usersPage.getTotalElements(),
                usersPage.getTotalPages(),
                usersPage.isLast()
        );
    }

    public UserResponse findUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return userMapper.toResponse(user);
    }

    public UserResponse getCurrentUser(CustomUserDetails currentUser) {
        User user = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toResponse(user);
    }

    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        if (request.getEmail() != null) {
            String normalizedEmail = normalizeEmail(request.getEmail());

            if (userRepository.existsByEmailAndIdNot(normalizedEmail, id)) {
                throw new DuplicateResourceException("Email already exists");
            }

            request.setEmail(normalizedEmail);
        }

        userMapper.updateUserFromDto(request, user);
        user.setUpdatedAt(now());

        User updated = userRepository.save(user);
        return userMapper.toResponse(updated);
    }

    public UserResponse updateMyProfile(CustomUserDetails currentUser, UpdateMyProfileRequest request) {
        User user = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (request.getEmail() != null) {
            String normalizedEmail = normalizeEmail(request.getEmail().toLowerCase());

            if (userRepository.existsByEmailAndIdNot(normalizedEmail, user.getId())) {
                throw new DuplicateResourceException("Email already exists");
            }

            user.setEmail(normalizedEmail);
        }

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }

        user.setUpdatedAt(now());

        User updated = userRepository.save(user);
        return userMapper.toResponse(updated);
    }

    public MessageResponse deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        if (!user.isActive()) {
            throw new BadRequestException("User is already inactive");
        }

        user.setActive(false);
        user.setUpdatedAt(now());
        userRepository.save(user);

        return new MessageResponse("User with id: " + id + " deleted successfully");
    }

    public UserResponse restoreUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        if (user.isActive()) {
            throw new BadRequestException("User is already active");
        }

        user.setActive(true);
        user.setUpdatedAt(now());

        User restored = userRepository.save(user);
        return userMapper.toResponse(restored);
    }

    public void changeMyPassword(CustomUserDetails currentUser, ChangePasswordRequest request) {
        User user = userRepository.findByIdAndActiveTrue(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("New password and confirm password do not match");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from current password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(now());
        userRepository.save(user);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private void validateSortBy(String sortBy) {
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new BadRequestException("Invalid sortBy value: " + sortBy);
        }
    }
}