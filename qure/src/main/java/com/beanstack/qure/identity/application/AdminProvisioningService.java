package com.beanstack.qure.identity.application;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.common.exception.EmailAlreadyExistsException;
import com.beanstack.qure.identity.api.dto.DoctorAccountRequest;
import com.beanstack.qure.identity.api.dto.DoctorAccountResponse;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

@Service
public class AdminProvisioningService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;

    private final SecureRandom secureRandom = new SecureRandom();

    public AdminProvisioningService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EmailVerificationService emailVerificationService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailVerificationService = emailVerificationService;
    }

    @Transactional
    public DoctorAccountResponse createDoctorAccount(
            DoctorAccountRequest request
    ) {

        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyExistsException();
        }

        String temporaryPassword = generateTemporaryPassword();

        User doctor = new User(
                email,
                passwordEncoder.encode(temporaryPassword),
                Role.DOCTOR,
                true
        );

        doctor = userRepository.saveAndFlush(doctor);
        emailVerificationService.sendVerificationEmail(doctor);

        return new DoctorAccountResponse(
                doctor.getId(),
                doctor.getEmail(),
                doctor.getRole().name(),
                temporaryPassword,
                doctor.mustChangePassword()
        );
    }

    private String generateTemporaryPassword() {

        byte[] bytes = new byte[24];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}