package com.beanstack.qure.queue.application;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import com.beanstack.qure.queue.api.dto.PatientQueueStatusResponse;
import com.beanstack.qure.queue.domain.DoctorDailyQueue;
import com.beanstack.qure.queue.domain.DoctorQueueEntry;
import com.beanstack.qure.queue.domain.QueueEntryStatus;
import com.beanstack.qure.queue.domain.QueueStatus;
import com.beanstack.qure.queue.infrastructure.DoctorDailyQueueRepository;
import com.beanstack.qure.queue.infrastructure.DoctorQueueEntryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PatientQueueQueryServiceTest {

    @Test
    void estimatesRemainingConsultationThenWaitingPatientsAndUsesQueueTimestamp() {
        ZoneId clinicZoneId = ZoneId.of("Asia/Kolkata");
        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);
        OffsetDateTime queueUpdatedAt = now.minusMinutes(1);
        OffsetDateTime patientEntryUpdatedAt = now.minusMinutes(2);
        UUID userId = UUID.randomUUID();
        UUID patientProfileId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        UUID dailyQueueId = UUID.randomUUID();
        UUID currentAppointmentId = UUID.randomUUID();

        PatientProfileRepository patientProfileRepository =
                mock(PatientProfileRepository.class);
        AppointmentRepository appointmentRepository =
                mock(AppointmentRepository.class);
        DoctorDailyQueueRepository dailyQueueRepository =
                mock(DoctorDailyQueueRepository.class);
        DoctorQueueEntryRepository queueEntryRepository =
                mock(DoctorQueueEntryRepository.class);

        PatientProfile patientProfile = mock(PatientProfile.class);
        Appointment patientAppointment = mock(Appointment.class);
        DoctorQueueEntry patientEntry = mock(DoctorQueueEntry.class);
        DoctorDailyQueue dailyQueue = mock(DoctorDailyQueue.class);
        DoctorQueueEntry currentlyServingEntry =
                mock(DoctorQueueEntry.class);
        Appointment currentAppointment = mock(Appointment.class);

        when(patientProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfile.getId()).thenReturn(patientProfileId);
        when(appointmentRepository.findByIdAndPatientProfileId(
                appointmentId,
                patientProfileId
        )).thenReturn(Optional.of(patientAppointment));
        when(patientAppointment.getId()).thenReturn(appointmentId);
        when(queueEntryRepository.findByAppointmentId(appointmentId))
                .thenReturn(Optional.of(patientEntry));
        when(patientEntry.getDailyQueueId()).thenReturn(dailyQueueId);
        when(patientEntry.getQueueNumber()).thenReturn(8);
        when(patientEntry.getStatus()).thenReturn(QueueEntryStatus.WAITING);
        when(patientEntry.getUpdatedAt()).thenReturn(patientEntryUpdatedAt);
        when(dailyQueueRepository.findById(dailyQueueId))
                .thenReturn(Optional.of(dailyQueue));
        when(dailyQueue.getId()).thenReturn(dailyQueueId);
        when(dailyQueue.getQueueDate()).thenReturn(now.toLocalDate());
        when(dailyQueue.getStatus()).thenReturn(QueueStatus.OPEN);
        when(dailyQueue.getUpdatedAt()).thenReturn(queueUpdatedAt);
        when(queueEntryRepository
                .countByDailyQueueIdAndQueueNumberLessThanAndStatusIn(
                        dailyQueueId,
                        8,
                        List.of(QueueEntryStatus.WAITING)
                )).thenReturn(1L);
        when(queueEntryRepository
                .findFirstByDailyQueueIdAndStatusOrderByQueueNumberAsc(
                        dailyQueueId,
                        QueueEntryStatus.IN_CONSULTATION
                )).thenReturn(Optional.of(currentlyServingEntry));
        when(currentlyServingEntry.getQueueNumber()).thenReturn(6);
        when(currentlyServingEntry.getAppointmentId())
                .thenReturn(currentAppointmentId);
        when(appointmentRepository.findById(currentAppointmentId))
                .thenReturn(Optional.of(currentAppointment));
        when(currentAppointment.getEndAt()).thenReturn(now.plusMinutes(5));

        PatientQueueQueryService service = new PatientQueueQueryService(
                patientProfileRepository,
                appointmentRepository,
                dailyQueueRepository,
                queueEntryRepository,
                clinicZoneId
        );
        ReflectionTestUtils.setField(
                service,
                "defaultConsultationDurationMinutes",
                15
        );

        PatientQueueStatusResponse response =
                service.getQueueStatus(userId, appointmentId);

        assertEquals(1, response.patientsAhead());
        assertEquals(6, response.currentlyServingQueueNumber());
        assertEquals(20, response.estimatedWaitMinutes());
        assertEquals(queueUpdatedAt, response.lastUpdatedAt());
    }
}
