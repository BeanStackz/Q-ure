package com.beanstack.qure.ai.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.beanstack.qure.ai.application.AiGenerationCost;
import com.beanstack.qure.ai.application.AiTokenUsage;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ai_summary_generations")
@Getter
@Setter
@NoArgsConstructor
public class AiSummaryGeneration {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "summary_type", nullable = false)
    private AiSummaryType summaryType;

    @Column(name = "consultation_id")
    private UUID consultationId;

    @Column(name = "patient_profile_id", nullable = false)
    private UUID patientProfileId;

    @Column(name = "doctor_profile_id", nullable = false)
    private UUID doctorProfileId;

    @Column(name = "generated_by_user_id", nullable = false)
    private UUID generatedByUserId;

    @Column(name = "model_name", nullable = false)
    private String modelName;

    @Column(name = "prompt_version", nullable = false)
    private String promptVersion;

    @Column(name = "source_fingerprint", nullable = false)
    private String sourceFingerprint;

    @Enumerated(EnumType.STRING)
    @Column(name = "generation_status", nullable = false)
    private AiGenerationStatus generationStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status")
    private AiReviewStatus reviewStatus;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "summary_content", columnDefinition = "jsonb")
    private JsonNode summaryContent;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewed_by_user_id")
    private UUID reviewedByUserId;

    @Column(name = "review_reason")
    private String reviewReason;

    @Column(name = "generation_started_at")
    private Instant generationStartedAt;

    @Column(name = "lease_expires_at")
    private Instant leaseExpiresAt;

    @Column(name = "prompt_tokens")
    private Integer promptTokens;

    @Column(name = "completion_tokens")
    private Integer completionTokens;

    @Column(name = "total_tokens")
    private Integer totalTokens;

    @Column(name = "estimated_input_cost", precision = 18, scale = 10)
    private BigDecimal estimatedInputCost;

    @Column(name = "estimated_output_cost", precision = 18, scale = 10)
    private BigDecimal estimatedOutputCost;

    @Column(name = "estimated_total_cost", precision = 18, scale = 10)
    private BigDecimal estimatedTotalCost;

    @Column(name = "cost_currency", length = 3)
    private String costCurrency;

    public void recordEstimatedCost(AiGenerationCost cost) {
        if (cost == null) {
            return;
        }

        this.estimatedInputCost = cost.inputCost();
        this.estimatedOutputCost = cost.outputCost();
        this.estimatedTotalCost = cost.totalCost();
        this.costCurrency = cost.currency();
    }

    public void recordTokenUsage(AiTokenUsage usage) {
        if (usage == null) {
            return;
        }

        this.promptTokens = usage.promptTokens();
        this.completionTokens = usage.completionTokens();
        this.totalTokens = usage.totalTokens();
    }
}