package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.api.dto.AiSummaryGenerationResponse;
import com.beanstack.qure.ai.domain.AiSummaryGeneration;
import com.beanstack.qure.ai.domain.AiSummaryType;
import com.beanstack.qure.ai.repository.AiSummaryGenerationRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AiSummaryQueryService {

    private final AiSummaryGenerationRepository generationRepository;
    private final DoctorProfileRepository doctorProfileRepository;

    @Transactional(readOnly = true)
    public AiSummaryGenerationResponse getConsultationSummary(
            UUID doctorUserId,
            UUID generationId
    ) {
        DoctorProfile doctor = doctorProfileRepository.findByUserId(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Doctor profile not found"
                ));

        if (doctor.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor profile is not approved"
            );
        }

        AiSummaryGeneration generation =
                generationRepository.findById(generationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "AI summary not found"
                        ));

        if (generation.getSummaryType() != AiSummaryType.CONSULTATION
                || !generation.getDoctorProfileId().equals(doctor.getId())) {
            // Avoid revealing whether another doctor's generation exists.
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "AI summary not found"
            );
        }

        return toResponse(generation);
    }

    private AiSummaryGenerationResponse toResponse(
            AiSummaryGeneration generation
    ) {
        return new AiSummaryGenerationResponse(
                generation.getId(),
                generation.getSummaryType(),
                generation.getConsultationId(),
                generation.getGenerationStatus(),
                generation.getReviewStatus(),
                generation.getSummaryContent(),
                generation.getModelName(),
                generation.getPromptVersion(),
                generation.getCreatedAt(),
                generation.getCompletedAt()
        );
    }
}