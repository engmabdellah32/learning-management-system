package com.global.lms.seed;

import com.global.lms.entity.Role;
import com.global.lms.entity.User;
import com.global.lms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {

        if (userRepository.existsByEmail("admin@lms.com")) {
            return;
        }

        User admin = new User();

        admin.setFullName("System Administrator");
        admin.setEmail("admin@lms.com");
        admin.setPassword(passwordEncoder.encode("Admin@123"));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        admin.setCreatedAt(LocalDateTime.now());
        admin.setUpdatedAt(LocalDateTime.now());

        userRepository.save(admin);

        System.out.println("======================================");
        System.out.println("Default admin account has been created");
        System.out.println("Email: admin@lms.com");
        System.out.println("Password: Admin@123");
        System.out.println("======================================");
    }
}