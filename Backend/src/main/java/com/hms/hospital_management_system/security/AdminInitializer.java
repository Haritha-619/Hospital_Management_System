package com.hms.hospital_management_system.security;

import com.hms.hospital_management_system.user.Role;
import com.hms.hospital_management_system.user.UserRepository;
import com.hms.hospital_management_system.user.UserService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final UserService userService;
    private final String adminPassword;

    public AdminInitializer(
            UserRepository userRepository,
            UserService userService,

            @Value("${hms.admin.password:}")
            String adminPassword
    ) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {

        if (adminPassword.isBlank()) {
            return;
        }

        if (!userRepository.existsByUsername("admin")) {

            userService.createUser(
                    "admin",
                    adminPassword,
                    Role.ADMIN
            );
        }
    }
}