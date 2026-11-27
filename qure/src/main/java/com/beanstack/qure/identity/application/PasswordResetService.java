package com.beanstack.qure.identity.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.identity.application.event.PasswordResetEmailEvent;
import com.beanstack.qure.identity.domain.PasswordResetToken;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.PasswordResetTokenRepository;
import com.beanstack.qure.identity.infrastructure.UserRepository;

@Service
public class PasswordResetService {

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final IdentityTokenGenerator tokenGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final String frontendBaseUrl;
    private final long expiryMinutes;

    public PasswordResetService(
            PasswordResetTokenRepository tokenRepository,
            UserRepository userRepository,
            IdentityTokenGenerator tokenGenerator,
            ApplicationEventPublisher eventPublisher,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService,
            @Value("${app.frontend.base-url}") String frontendBaseUrl,
            @Value("${app.identity.password-reset-expiry-minutes:15}")
            long expiryMinutes
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.tokenGenerator = tokenGenerator;
        this.eventPublisher = eventPublisher;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.frontendBaseUrl = frontendBaseUrl;
        this.expiryMinutes = expiryMinutes;
    }

    @Transactional
    public void requestPasswordReset(String email) {

        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {

            if (!user.isActive()) {
                return;
            }

            tokenRepository.consumeAllForUser(user.getId());

            String rawToken = tokenGenerator.generateToken();
            String tokenHash = tokenGenerator.hashToken(rawToken);

            PasswordResetToken token = new PasswordResetToken(
                    user.getId(),
                    tokenHash,
                    Instant.now().plus(expiryMinutes, ChronoUnit.MINUTES)
            );

            tokenRepository.save(token);

            String resetUrl = frontendBaseUrl
                    + "/reset-password?token=" + rawToken;

            eventPublisher.publishEvent(
                    new PasswordResetEmailEvent(
                            user.getEmail(),
                            resetUrl
                    )
            );
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {

        String tokenHash = tokenGenerator.hashToken(rawToken);

        PasswordResetToken token = tokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid or expired password reset token"
                ));

        if (!token.isValid()) {
            throw new IllegalArgumentException(
                    "Invalid or expired password reset token"
            );
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid password reset token"
                ));

        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    "Unable to reset password for this account"
            );
        }

        user.changePassword(passwordEncoder.encode(newPassword));
        token.consume();

        userRepository.save(user);
        tokenRepository.save(token);

        tokenRepository.consumeAllForUser(user.getId());
        refreshTokenService.revokeAll(user.getId());
    }
}