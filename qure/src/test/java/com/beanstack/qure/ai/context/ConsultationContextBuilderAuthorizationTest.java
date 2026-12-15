package com.beanstack.qure.ai.context;

import com.beanstack.qure.consultation.application.ClinicalRecordAccessAuditService;
import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationStatus;
import com.beanstack.qure.consultation.infrastructure.ClinicalNoteRepository;
import com.beanstack.qure.consultation.infrastructure.ClinicalRecordAmendmentRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationDiagnosisRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationVitalsRepository;
import com.beanstack.qure.consultation.infrastructure.PrescriptionItemRepository;
import com.beanstack.qure.consultation.infrastructure.PrescriptionRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ConsultationContextBuilderAuthorizationTest {

    @Test
    void doesNotBuildContextForConsultationAssignedToAnotherDoctor() {
        UUID doctorUserId = UUID.randomUUID();
        UUID doctorProfileId = UUID.randomUUID();
        UUID consultationId = UUID.randomUUID();
        Fixture fixture = fixture(doctorUserId, doctorProfileId);
        Consultation consultation = mock(Consultation.class);

        when(fixture.consultationRepository().findById(consultationId))
                .thenReturn(Optional.of(consultation));
        when(consultation.getDoctorProfileId())
                .thenReturn(UUID.randomUUID());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> fixture.builder().build(doctorUserId, consultationId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(fixture.accessAuditService());
        verifyNoInteractions(
                fixture.clinicalNoteRepository(),
                fixture.diagnosisRepository(),
                fixture.vitalsRepository(),
                fixture.prescriptionRepository(),
                fixture.prescriptionItemRepository(),
                fixture.amendmentRepository()
        );
    }

    @Test
    void doesNotBuildContextForAnIncompleteConsultation() {
        UUID doctorUserId = UUID.randomUUID();
        UUID doctorProfileId = UUID.randomUUID();
        UUID consultationId = UUID.randomUUID();
        Fixture fixture = fixture(doctorUserId, doctorProfileId);
        Consultation consultation = mock(Consultation.class);

        when(fixture.consultationRepository().findById(consultationId))
                .thenReturn(Optional.of(consultation));
        when(consultation.getDoctorProfileId()).thenReturn(doctorProfileId);
        when(consultation.getStatus())
                .thenReturn(ConsultationStatus.IN_PROGRESS);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> fixture.builder().build(doctorUserId, consultationId)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(fixture.accessAuditService());
    }

    private Fixture fixture(UUID doctorUserId, UUID doctorProfileId) {
        ConsultationRepository consultationRepository =
                mock(ConsultationRepository.class);
        ClinicalNoteRepository clinicalNoteRepository =
                mock(ClinicalNoteRepository.class);
        ConsultationDiagnosisRepository diagnosisRepository =
                mock(ConsultationDiagnosisRepository.class);
        ConsultationVitalsRepository vitalsRepository =
                mock(ConsultationVitalsRepository.class);
        PrescriptionRepository prescriptionRepository =
                mock(PrescriptionRepository.class);
        PrescriptionItemRepository prescriptionItemRepository =
                mock(PrescriptionItemRepository.class);
        ClinicalRecordAmendmentRepository amendmentRepository =
                mock(ClinicalRecordAmendmentRepository.class);
        DoctorProfileRepository doctorProfileRepository =
                mock(DoctorProfileRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        ClinicalRecordAccessAuditService accessAuditService =
                mock(ClinicalRecordAccessAuditService.class);

        User doctorUser = mock(User.class);
        when(doctorUser.getRole()).thenReturn(Role.DOCTOR);
        when(doctorUser.isActive()).thenReturn(true);
        when(doctorUser.isEmailVerified()).thenReturn(true);
        when(userRepository.findById(doctorUserId))
                .thenReturn(Optional.of(doctorUser));

        DoctorProfile doctorProfile = mock(DoctorProfile.class);
        when(doctorProfile.getId()).thenReturn(doctorProfileId);
        when(doctorProfile.getProfileStatus())
                .thenReturn(DoctorProfileStatus.APPROVED);
        when(doctorProfileRepository.findByUserId(doctorUserId))
                .thenReturn(Optional.of(doctorProfile));

        ConsultationContextBuilder builder =
                new ConsultationContextBuilder(
                        consultationRepository,
                        clinicalNoteRepository,
                        diagnosisRepository,
                        vitalsRepository,
                        prescriptionRepository,
                        prescriptionItemRepository,
                        amendmentRepository,
                        doctorProfileRepository,
                        userRepository,
                        accessAuditService
                );

        return new Fixture(
                builder,
                consultationRepository,
                clinicalNoteRepository,
                diagnosisRepository,
                vitalsRepository,
                prescriptionRepository,
                prescriptionItemRepository,
                amendmentRepository,
                accessAuditService
        );
    }

    private record Fixture(
            ConsultationContextBuilder builder,
            ConsultationRepository consultationRepository,
            ClinicalNoteRepository clinicalNoteRepository,
            ConsultationDiagnosisRepository diagnosisRepository,
            ConsultationVitalsRepository vitalsRepository,
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository prescriptionItemRepository,
            ClinicalRecordAmendmentRepository amendmentRepository,
            ClinicalRecordAccessAuditService accessAuditService
    ) {}
}
