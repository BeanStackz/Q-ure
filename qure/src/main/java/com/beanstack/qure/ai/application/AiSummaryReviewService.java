package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.api.dto.AiSummaryReviewRequest;
import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.domain.AiReviewStatus;
import com.beanstack.qure.ai.domain.AiSummaryGeneration;
import com.beanstack.qure.ai.domain.AiSummaryReviewDecision;
import com.beanstack.qure.ai.repository.AiSummaryGenerationRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AiSummaryReviewService {

    private final AiSummaryGenerationRepository generationRepository;
    private final DoctorProfileRepository doctorProfileRepository;

    @Transactional
    public void review(
            UUID doctorUserId,
            UUID generationId,
            AiSummaryReviewRequest request
    ) {
        if (request == null || request.decision() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Review decision is required"
            );
        }

        DoctorProfile doctor = doctorProfileRepository.findByUserId(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Doctor profile not found"
                ));

        if (!"APPROVED".equals(doctor.getProfileStatus().name())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor profile is not approved"
            );
        }

        AiSummaryGeneration generation =
                generationRepository.findByIdForUpdate(generationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "AI summary not found"
                        ));

        // Do not allow a doctor to review another doctor's generation.
        if (!generation.getDoctorProfileId().equals(doctor.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "AI summary not found"
            );
        }

        // Only successfully generated drafts can be reviewed.
        if (generation.getGenerationStatus() != AiGenerationStatus.GENERATED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only generated summaries can be reviewed"
            );
        }

        // Enforce one-time review.
        if (generation.getReviewStatus() != AiReviewStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This summary has already been reviewed"
            );
        }

        String reason = request.reason() == null
                ? null
                : request.reason().trim();

        if (request.decision() == AiSummaryReviewDecision.REJECT
                && (reason == null || reason.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A rejection reason is required"
            );
        }

        generation.setReviewStatus(
                request.decision() == AiSummaryReviewDecision.APPROVE
                        ? AiReviewStatus.APPROVED
                        : AiReviewStatus.REJECTED
        );

        generation.setReviewedAt(Instant.now());
        generation.setReviewedByUserId(doctorUserId);
        generation.setReviewReason(reason);

        generationRepository.save(generation);
    }
}