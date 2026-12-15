package com.beanstack.qure.ai.repository;

import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.domain.AiSummaryGeneration;
import com.beanstack.qure.ai.domain.AiSummaryType;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AiSummaryGenerationRepository
        extends JpaRepository<AiSummaryGeneration, UUID> {

        Optional<AiSummaryGeneration>
        findFirstByConsultationIdAndDoctorProfileIdAndSummaryTypeOrderByCreatedAtDescIdDesc(
                UUID consultationId,
                UUID doctorProfileId,
                AiSummaryType summaryType
        );

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT g FROM AiSummaryGeneration g WHERE g.id = :id")
        Optional<AiSummaryGeneration> findByIdForUpdate(@Param("id") UUID id);

        @Modifying
        @Transactional
        @Query("""
                UPDATE AiSummaryGeneration g
                SET g.generationStatus = :failedStatus,
                    g.reviewStatus = null,
                    g.errorCode = :errorCode,
                    g.completedAt = :now,
                    g.leaseExpiresAt = null
                WHERE g.generationStatus = :generatingStatus
                  AND g.leaseExpiresAt IS NOT NULL
                  AND g.leaseExpiresAt < :now
                """)
        int failExpiredGenerations(
                @Param("generatingStatus")
                AiGenerationStatus generatingStatus,
                @Param("failedStatus")
                AiGenerationStatus failedStatus,
                @Param("errorCode")
                String errorCode,
                @Param("now")
                Instant now
        );
}