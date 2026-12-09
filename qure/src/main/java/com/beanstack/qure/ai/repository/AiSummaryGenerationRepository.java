package com.beanstack.qure.ai.repository;

import com.beanstack.qure.ai.domain.AiSummaryGeneration;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AiSummaryGenerationRepository
        extends JpaRepository<AiSummaryGeneration, UUID> {

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT g FROM AiSummaryGeneration g WHERE g.id = :id")
        Optional<AiSummaryGeneration> findByIdForUpdate(@Param("id") UUID id);
}