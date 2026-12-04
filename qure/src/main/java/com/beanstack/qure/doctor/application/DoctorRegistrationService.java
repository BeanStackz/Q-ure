package com.beanstack.qure.doctor.application;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.common.exception.EmailAlreadyExistsException;
import com.beanstack.qure.doctor.api.dto.DoctorProfileRequest;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.api.dto.DoctorRegistrationRequest;
import com.beanstack.qure.identity.application.EmailVerificationService;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

@Service
public class DoctorRegistrationService {

    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;

    public DoctorRegistrationService(
            UserRepository userRepository,
            DoctorProfileRepository doctorProfileRepository,
            PasswordEncoder passwordEncoder,
            EmailVerificationService emailVerificationService
    ) {
        this.userRepository = userRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailVerificationService = emailVerificationService;
    }

    @Transactional
    public void register(DoctorRegistrationRequest request) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyExistsException();
        }

        User doctor = userRepository.save(new User(
                email,
                passwordEncoder.encode(request.password()),
                Role.DOCTOR
        ));

        DoctorProfileRequest profileRequest = request.profile();
        DoctorProfile profile = new DoctorProfile(
                doctor.getId(),
                normalize(profileRequest.displayName()),
                normalize(profileRequest.specialization()),
                normalize(profileRequest.qualifications()),
                profileRequest.experienceYears(),
                normalize(profileRequest.bio()),
                normalize(profileRequest.department()),
                profileRequest.consultationFee(),
                normalize(profileRequest.clinicAddress())
        );

        doctorProfileRepository.save(profile);
        emailVerificationService.sendVerificationEmail(doctor);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
