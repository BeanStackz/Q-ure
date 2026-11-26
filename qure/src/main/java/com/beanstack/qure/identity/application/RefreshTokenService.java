package com.beanstack.qure.identity.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.common.exception.InvalidRefreshTokenException;
import com.beanstack.qure.common.exception.RefreshTokenReuseException;
import com.beanstack.qure.identity.domain.RefreshToken;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.RefreshTokenRepository;
import com.beanstack.qure.identity.infrastructure.UserRepository;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository tokenRepository;
    private final UserRepository userRepository;

    private final long expiration;

    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(
            RefreshTokenRepository tokenRepository,
            UserRepository userRepository,
            @Value("${app.jwt.refresh-token-expiration}") long expiration
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.expiration = expiration;
    }

    public record RotatedToken(
            User user,
            String refreshToken
    ) {}

    // Initial login: create a new token family.
    @Transactional
    public String createToken(User user) {
        return createToken(user, UUID.randomUUID());
    }

    // Subsequent refresh: retain the existing token family.
    private String createToken(User user, UUID familyId) {

        String rawToken = generateRawToken();

        RefreshToken token = new RefreshToken(
                user.getId(),
                familyId,
                hashToken(rawToken),
                Instant.now().plusSeconds(expiration)
        );

        tokenRepository.save(token);

        return rawToken;
    }

    @Transactional(
        noRollbackFor = {
            RefreshTokenReuseException.class,
            InvalidRefreshTokenException.class
        }
    )
    public RotatedToken rotate(String rawToken) {

        String tokenHash = hashToken(rawToken);

        RefreshToken current = tokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(InvalidRefreshTokenException::new);

        // A revoked token with a replacement indicates
        // that it was already rotated.
        if (current.isRevoked()) {

            if (current.isReplaced()) {
                revokeFamily(current.getFamilyId());

                throw new RefreshTokenReuseException();
            }

            throw new InvalidRefreshTokenException();
        }

        if (current.isExpired()) {
            current.revoke();
            throw new InvalidRefreshTokenException();
        }

        User user = userRepository.findById(current.getUserId())
                .orElseThrow(InvalidRefreshTokenException::new);

        if (!user.isActive()) {
            revokeFamily(current.getFamilyId());
            throw new InvalidRefreshTokenException();
        }

        // Generate replacement within the same family.
        String newRawToken = generateRawToken();

        RefreshToken replacement = new RefreshToken(
                user.getId(),
                current.getFamilyId(),
                hashToken(newRawToken),
                Instant.now().plusSeconds(expiration)
        );

        // Persist first to obtain the replacement UUID.
        replacement = tokenRepository.saveAndFlush(replacement);

        // Revoke the old token and establish the chain.
        current.replaceWith(replacement.getId());

        return new RotatedToken(user, newRawToken);
    }

    @Transactional
    public void revoke(String rawToken) {

        String hash = hashToken(rawToken);

        RefreshToken token = tokenRepository
                .findByTokenHashForUpdate(hash)
                .orElse(null);

        if (token != null && !token.isRevoked()) {
            token.revoke();
        }
    }

    @Transactional
    public void revokeAll(UUID userId) {

        List<RefreshToken> tokens =
                tokenRepository.findActiveTokensForUser(userId);

        tokens.forEach(RefreshToken::revoke);
    }

    private void revokeFamily(UUID familyId) {

        List<RefreshToken> family =
                tokenRepository.findFamilyForUpdate(familyId);

        family.forEach(RefreshToken::revoke);
    }

    private String generateRawToken() {

        byte[] bytes = new byte[32];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hashToken(String rawToken) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8)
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