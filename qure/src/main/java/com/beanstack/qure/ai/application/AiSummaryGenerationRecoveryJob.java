package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.repository.AiSummaryGenerationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class AiSummaryGenerationRecoveryJob {

    private final AiSummaryGenerationRepository generationRepository;

    @Scheduled(
            fixedDelayString =
                    "${app.ai.generation.recovery-interval-ms:30000}"
    )
    public void recoverExpiredGenerations() {
        int recovered = generationRepository.failExpiredGenerations(
                AiGenerationStatus.GENERATING,
                AiGenerationStatus.FAILED,
                "GENERATION_LEASE_EXPIRED",
                Instant.now()
        );

        if (recovered > 0) {
            log.warn(
                    "Recovered {} abandoned AI summary generations",
                    recovered
            );
        }
    }
}
