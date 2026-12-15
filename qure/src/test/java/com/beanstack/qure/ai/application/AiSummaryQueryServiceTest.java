package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.domain.AiSummaryFreshnessStatus;
import com.beanstack.qure.ai.domain.AiSummaryGeneration;
import com.beanstack.qure.ai.domain.AiSummaryType;
import com.beanstack.qure.ai.repository.AiSummaryGenerationRepository;
import com.beanstack.qure.ai.repository.AiSummarySourceRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiSummaryQueryServiceTest {

    @Test
    void retrievesLatestConsultationSummaryForAuthenticatedDoctor() {
        UUID doctorUserId = UUID.randomUUID();
        UUID doctorProfileId = UUID.randomUUID();
        UUID consultationId = UUID.randomUUID();
        UUID generationId = UUID.randomUUID();

        DoctorProfile doctor = approvedDoctor(doctorProfileId);
        AiSummaryGeneration generation = new AiSummaryGeneration();
        generation.setId(generationId);
        generation.setConsultationId(consultationId);
        generation.setDoctorProfileId(doctorProfileId);
        generation.setSummaryType(AiSummaryType.CONSULTATION);
        generation.setGenerationStatus(AiGenerationStatus.FAILED);
        generation.setErrorCode("GENERATION_LEASE_EXPIRED");
        generation.setCreatedAt(Instant.parse("2026-01-01T10:00:00Z"));

        AiSummaryGenerationRepository generationRepository =
                mock(AiSummaryGenerationRepository.class);
        AiSummarySourceRepository sourceRepository =
                mock(AiSummarySourceRepository.class);
        DoctorProfileRepository doctorProfileRepository =
                mock(DoctorProfileRepository.class);
        AiSummaryFreshnessService freshnessService =
                mock(AiSummaryFreshnessService.class);

        when(doctorProfileRepository.findByUserId(doctorUserId))
                .thenReturn(Optional.of(doctor));
        when(generationRepository
                .findFirstByConsultationIdAndDoctorProfileIdAndSummaryTypeOrderByCreatedAtDescIdDesc(
                        consultationId,
                        doctorProfileId,
                        AiSummaryType.CONSULTATION
                ))
                .thenReturn(Optional.of(generation));
        when(sourceRepository
                .findBySummaryGenerationIdOrderByCapturedAtAsc(generationId))
                .thenReturn(List.of());

        AiSummaryQueryService service = new AiSummaryQueryService(
                generationRepository,
                sourceRepository,
                doctorProfileRepository,
                freshnessService
        );

        var response = service.getLatestConsultationSummary(
                doctorUserId,
                consultationId
        );

        assertEquals(generationId, response.generationId());
        assertEquals(consultationId, response.consultationId());
        assertEquals(AiSummaryType.CONSULTATION, response.summaryType());
        assertEquals(AiGenerationStatus.FAILED, response.generationStatus());
        assertEquals("GENERATION_LEASE_EXPIRED", response.errorCode());
        assertEquals(
                AiSummaryFreshnessStatus.NOT_APPLICABLE,
                response.freshnessStatus()
        );
        verify(generationRepository)
                .findFirstByConsultationIdAndDoctorProfileIdAndSummaryTypeOrderByCreatedAtDescIdDesc(
                        consultationId,
                        doctorProfileId,
                        AiSummaryType.CONSULTATION
                );
        verifyNoInteractions(freshnessService);
    }

    @Test
    void returnsNotFoundWhenDoctorHasNoSummaryForConsultation() {
        UUID doctorUserId = UUID.randomUUID();
        UUID doctorProfileId = UUID.randomUUID();
        UUID consultationId = UUID.randomUUID();

        AiSummaryGenerationRepository generationRepository =
                mock(AiSummaryGenerationRepository.class);
        AiSummaryQueryService service = new AiSummaryQueryService(
                generationRepository,
                mock(AiSummarySourceRepository.class),
                doctorProfileRepository(doctorUserId, doctorProfileId),
                mock(AiSummaryFreshnessService.class)
        );
        when(generationRepository
                .findFirstByConsultationIdAndDoctorProfileIdAndSummaryTypeOrderByCreatedAtDescIdDesc(
                        consultationId,
                        doctorProfileId,
                        AiSummaryType.CONSULTATION
                ))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getLatestConsultationSummary(
                        doctorUserId,
                        consultationId
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private DoctorProfile approvedDoctor(UUID doctorProfileId) {
        DoctorProfile doctor = mock(DoctorProfile.class);
        when(doctor.getId()).thenReturn(doctorProfileId);
        when(doctor.getProfileStatus()).thenReturn(DoctorProfileStatus.APPROVED);
        return doctor;
    }

    private DoctorProfileRepository doctorProfileRepository(
            UUID doctorUserId,
            UUID doctorProfileId
    ) {
        DoctorProfileRepository repository = mock(DoctorProfileRepository.class);
        DoctorProfile doctor = approvedDoctor(doctorProfileId);
        when(repository.findByUserId(doctorUserId))
                .thenReturn(Optional.of(doctor));
        return repository;
    }
}
