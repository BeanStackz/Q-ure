package com.beanstack.qure.ai.repository;

import com.beanstack.qure.ai.domain.AiSummaryGeneration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AiSummaryGenerationRepository
        extends JpaRepository<AiSummaryGeneration, UUID> {
}