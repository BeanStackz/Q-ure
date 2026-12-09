package com.beanstack.qure.ai.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "ai_summary_sources",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_ai_summary_source_generation_consultation",
            columnNames = {"summary_generation_id", "consultation_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class AiSummarySource {

    @Id
    private UUID id;

    @Column(name = "summary_generation_id", nullable = false)
    private UUID summaryGenerationId;

    @Column(name = "consultation_id", nullable = false)
    private UUID consultationId;

    @Column(name = "source_fingerprint", nullable = false)
    private String sourceFingerprint;

    @Column(name = "captured_at", nullable = false)
    private Instant capturedAt;
}