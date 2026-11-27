package com.beanstack.qure.identity.application;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

@Service
public class AdminBootstrapService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public boolean createInitialAdmin(
            String email,
            String password
    ) {

        if (email == null || email.isBlank()
                || password == null || password.length() < 12) {
            throw new IllegalArgumentException(
                    "Valid bootstrap admin credentials are required"
            );
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            return false;
        }

        if (userRepository.existsByRole(Role.ADMIN)) {
            return false;
        }

        User admin = new User(
                email.trim().toLowerCase(),
                passwordEncoder.encode(password),
                Role.ADMIN,
                false
        );

        admin.markEmailVerified();
        userRepository.save(admin);

        return true;
    }
}