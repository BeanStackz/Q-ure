package com.beanstack.qure.identity.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.beanstack.qure.identity.domain.EmailVerificationToken;

import jakarta.persistence.LockModeType;

public interface EmailVerificationTokenRepository
        extends JpaRepository<EmailVerificationToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT t FROM EmailVerificationToken t
        WHERE t.tokenHash = :tokenHash
    """)
    Optional<EmailVerificationToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Modifying
    @Query("""
        UPDATE EmailVerificationToken t
        SET t.consumedAt = CURRENT_TIMESTAMP
        WHERE t.userId = :userId
          AND t.consumedAt IS NULL
    """)
    void consumeAllForUser(@Param("userId") UUID userId);
}