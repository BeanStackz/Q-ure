package com.beanstack.qure.ai.context;

import com.beanstack.qure.ai.application.AiSummaryPersistenceService;
import com.beanstack.qure.ai.application.PatientHistorySummaryPreparationService;
import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationStatus;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.patient.domain.PatientHistoryAccessGrant;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientHistoryAccessGrantRepository;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PatientHistoryContextBuilderConsentTest {

    @Test
    void revokedConsentPreventsNewHistoryGeneration() {
        Fixture fixture = fixture(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> fixture.preparationService().prepare(
                        fixture.doctorUserId(),
                        fixture.patientProfileId()
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verifyNoInteractions(fixture.persistenceService());
        verifyNoInteractions(fixture.consultationRepository());
    }

    @Test
    void patientHistoryQueriesOnlyCompletedConsultations() {
        Fixture fixture = fixture(true);
        when(fixture.consultationRepository()
                .findByPatientProfileIdAndStatusOrderByStartedAtDesc(
                        eq(fixture.patientProfileId()),
                        eq(ConsultationStatus.COMPLETED),
                        any(Pageable.class)
                ))
                .thenReturn(new PageImpl<>(List.<Consultation>of()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> fixture.preparationService().prepare(
                        fixture.doctorUserId(),
                        fixture.patientProfileId()
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(fixture.consultationRepository())
                .findByPatientProfileIdAndStatusOrderByStartedAtDesc(
                        fixture.patientProfileId(),
                        ConsultationStatus.COMPLETED,
                        PageRequest.of(0, 20)
                );
        verifyNoInteractions(fixture.persistenceService());
    }

    private Fixture fixture(boolean consentGranted) {
        UUID doctorUserId = UUID.randomUUID();
        UUID doctorProfileId = UUID.randomUUID();
        UUID patientProfileId = UUID.randomUUID();
        UUID patientUserId = UUID.randomUUID();

        PatientHistoryAccessGrantRepository grantRepository =
                mock(PatientHistoryAccessGrantRepository.class);
        PatientProfileRepository patientProfileRepository =
                mock(PatientProfileRepository.class);
        DoctorProfileRepository doctorProfileRepository =
                mock(DoctorProfileRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        ConsultationRepository consultationRepository =
                mock(ConsultationRepository.class);
        ConsultationContextBuilder consultationContextBuilder =
                mock(ConsultationContextBuilder.class);

        User doctorUser = eligibleUser(Role.DOCTOR);
        User patientUser = eligibleUser(Role.PATIENT);
        when(userRepository.findById(doctorUserId))
                .thenReturn(Optional.of(doctorUser));
        when(userRepository.findById(patientUserId))
                .thenReturn(Optional.of(patientUser));

        DoctorProfile doctor = mock(DoctorProfile.class);
        when(doctor.getId()).thenReturn(doctorProfileId);
        when(doctor.getProfileStatus())
                .thenReturn(DoctorProfileStatus.APPROVED);
        when(doctorProfileRepository.findByUserId(doctorUserId))
                .thenReturn(Optional.of(doctor));

        PatientProfile patient = mock(PatientProfile.class);
        when(patient.getId()).thenReturn(patientProfileId);
        when(patient.getUserId()).thenReturn(patientUserId);
        when(patientProfileRepository.findById(patientProfileId))
                .thenReturn(Optional.of(patient));

        Optional<PatientHistoryAccessGrant> activeGrant = consentGranted
                ? Optional.of(new PatientHistoryAccessGrant(
                        patientProfileId,
                        doctorProfileId,
                        patientUserId,
                        "patient-history-access-v1"
                ))
                : Optional.empty();
        when(grantRepository.findActiveGrantForUpdate(
                patientProfileId,
                doctorProfileId
        )).thenReturn(activeGrant);

        PatientHistoryContextBuilder contextBuilder =
                new PatientHistoryContextBuilder(
                        grantRepository,
                        patientProfileRepository,
                        doctorProfileRepository,
                        userRepository,
                        consultationRepository,
                        consultationContextBuilder,
                        mock(ClinicalContextSanitizer.class),
                        mock(ConsultationContextFingerprint.class),
                        new ObjectMapper()
                );

        AiSummaryPersistenceService persistenceService =
                mock(AiSummaryPersistenceService.class);
        PatientHistorySummaryPreparationService preparationService =
                new PatientHistorySummaryPreparationService(
                        contextBuilder,
                        persistenceService
                );

        return new Fixture(
                doctorUserId,
                patientProfileId,
                consultationRepository,
                persistenceService,
                preparationService
        );
    }

    private User eligibleUser(Role role) {
        User user = mock(User.class);
        when(user.getRole()).thenReturn(role);
        when(user.isActive()).thenReturn(true);
        when(user.isEmailVerified()).thenReturn(true);
        return user;
    }

    private record Fixture(
            UUID doctorUserId,
            UUID patientProfileId,
            ConsultationRepository consultationRepository,
            AiSummaryPersistenceService persistenceService,
            PatientHistorySummaryPreparationService preparationService
    ) {}
}
