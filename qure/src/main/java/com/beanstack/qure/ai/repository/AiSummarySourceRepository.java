package com.beanstack.qure.ai.repository;

import com.beanstack.qure.ai.domain.AiSummarySource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AiSummarySourceRepository
        extends JpaRepository<AiSummarySource, UUID> {

    List<AiSummarySource>
    findBySummaryGenerationIdOrderByCapturedAtAsc(UUID summaryGenerationId);
}