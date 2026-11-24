package com.beanstack.qure.identity.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.identity.domain.RefreshToken;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.RefreshTokenRepository;

@Service 
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final long expiration;

    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(
            RefreshTokenRepository repository,
            @Value("${app.jwt.refresh-token-expiration}") long expiration
    ) {
        this.repository = repository;
        this.expiration = expiration;
    }

    @Transactional
    public String createToken(User user) {

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String tokenHash = hashToken(rawToken);

        RefreshToken token = new RefreshToken(
                user.getId(),
                UUID.randomUUID(),
                tokenHash,
                Instant.now().plusSeconds(expiration)
        );

        repository.save(token);

        return rawToken;
    }

    public String hashToken(String token) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to hash refresh token",
                    exception
            );
        }
    }
}
