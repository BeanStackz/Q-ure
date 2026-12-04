package com.beanstack.qure.identity.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.identity.application.event.VerificationEmailEvent;
import com.beanstack.qure.identity.domain.EmailVerificationToken;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.EmailVerificationTokenRepository;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.doctor.application.DoctorProfileService;

@Service
public class EmailVerificationService {

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final DoctorProfileService doctorProfileService;
    private final IdentityTokenGenerator tokenGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final String frontendBaseUrl;
    private final long expiryHours;

    public EmailVerificationService(
            EmailVerificationTokenRepository tokenRepository,
            UserRepository userRepository,
            DoctorProfileService doctorProfileService,
            IdentityTokenGenerator tokenGenerator,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.frontend.base-url}") String frontendBaseUrl,
            @Value("${app.identity.email-verification-expiry-hours:24}")
            long expiryHours
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.doctorProfileService = doctorProfileService;
        this.tokenGenerator = tokenGenerator;
        this.eventPublisher = eventPublisher;
        this.frontendBaseUrl = frontendBaseUrl;
        this.expiryHours = expiryHours;
    }

    @Transactional
    public void sendVerificationEmail(User user) {

        if (user.isEmailVerified()) {
            return;
        }

        tokenRepository.consumeAllForUser(user.getId());

        String rawToken = tokenGenerator.generateToken();
        String tokenHash = tokenGenerator.hashToken(rawToken);

        EmailVerificationToken token = new EmailVerificationToken(
                user.getId(),
                tokenHash,
                Instant.now().plus(expiryHours, ChronoUnit.HOURS)
        );

        tokenRepository.save(token);

        String verificationUrl = frontendBaseUrl
                + "/verify-email?token=" + rawToken;

        eventPublisher.publishEvent(
                new VerificationEmailEvent(
                        user.getEmail(),
                        verificationUrl
                )
        );
    }

    @Transactional
    public void verifyEmail(String rawToken) {

        String tokenHash = tokenGenerator.hashToken(rawToken);

        EmailVerificationToken token = tokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid or expired verification token"
                ));

        if (!token.isValid()) {
            throw new IllegalArgumentException(
                    "Invalid or expired verification token"
            );
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid verification token"
                ));

        user.verifyEmail();
        token.consume();

        userRepository.save(user);
        tokenRepository.save(token);

        if (user.getRole() == Role.DOCTOR) {
            doctorProfileService.approveProfileAfterEmailVerification(
                    user.getId()
            );
        }
    }
}