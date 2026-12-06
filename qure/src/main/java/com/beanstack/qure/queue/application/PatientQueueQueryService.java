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

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PatientQueueQueryService {

    private final PatientProfileRepository patientProfileRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorDailyQueueRepository dailyQueueRepository;
    private final DoctorQueueEntryRepository queueEntryRepository;
    private final ZoneId clinicZoneId;

    @Value("${app.queue.default-consultation-duration-minutes:15}")
    private int defaultConsultationDurationMinutes;

    public PatientQueueStatusResponse getQueueStatus(
            UUID patientUserId,
            UUID appointmentId
    ) {

        PatientProfile patientProfile = patientProfileRepository
                .findByUserId(patientUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient profile not found"
                ));

        Appointment appointment = appointmentRepository
                .findByIdAndPatientProfileId(
                        appointmentId,
                        patientProfile.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Appointment not found"
                ));

        DoctorQueueEntry queueEntry = queueEntryRepository
                .findByAppointmentId(appointment.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Queue entry has not been created for this appointment"
                ));

        DoctorDailyQueue dailyQueue = dailyQueueRepository
                .findById(queueEntry.getDailyQueueId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Daily queue not found"
                ));

        long waitingPatientsAhead = 0;

        if (queueEntry.getStatus() == QueueEntryStatus.WAITING) {
            waitingPatientsAhead = queueEntryRepository
                    .countByDailyQueueIdAndQueueNumberLessThanAndStatusIn(
                            dailyQueue.getId(),
                            queueEntry.getQueueNumber(),
                            List.of(QueueEntryStatus.WAITING)
                    );
        }

        DoctorQueueEntry currentlyServingEntry = queueEntryRepository
                .findFirstByDailyQueueIdAndStatusOrderByQueueNumberAsc(
                        dailyQueue.getId(),
                        QueueEntryStatus.IN_CONSULTATION
                )
                .orElse(null);

        Integer currentlyServingQueueNumber = currentlyServingEntry == null
                ? null
                : currentlyServingEntry.getQueueNumber();

        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

        Integer estimatedWaitMinutes = calculateEstimatedWaitMinutes(
                queueEntry,
                dailyQueue,
                waitingPatientsAhead,
                currentlyServingEntry,
                now
        );

        OffsetDateTime lastUpdatedAt =
                queueEntry.getUpdatedAt().isAfter(dailyQueue.getUpdatedAt())
                        ? queueEntry.getUpdatedAt()
                        : dailyQueue.getUpdatedAt();

        return new PatientQueueStatusResponse(
                appointment.getId(),
                dailyQueue.getQueueDate(),
                queueEntry.getQueueNumber(),
                dailyQueue.getStatus(),
                queueEntry.getStatus(),
                waitingPatientsAhead,
                currentlyServingQueueNumber,
                estimatedWaitMinutes,
                lastUpdatedAt
        );
    }

    private Integer calculateEstimatedWaitMinutes(
            DoctorQueueEntry patientEntry,
            DoctorDailyQueue dailyQueue,
            long waitingPatientsAhead,
            DoctorQueueEntry currentlyServingEntry,
            OffsetDateTime now
    ) {

        if (patientEntry.getStatus() == QueueEntryStatus.IN_CONSULTATION) {
            return 0;
        }

        if (patientEntry.getStatus() != QueueEntryStatus.WAITING) {
            return null;
        }

        if (dailyQueue.getStatus() == QueueStatus.CLOSED) {
            return null;
        }

        long remainingConsultationMinutes = 0;

        if (currentlyServingEntry != null
                && currentlyServingEntry.getQueueNumber()
                        < patientEntry.getQueueNumber()) {

            Appointment currentAppointment = appointmentRepository
                    .findById(currentlyServingEntry.getAppointmentId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Appointment for current queue entry not found"
                    ));

            long remainingMillis = Duration.between(
                    now,
                    currentAppointment.getEndAt()
            ).toMillis();

            remainingConsultationMinutes = Math.max(
                    0,
                    (remainingMillis + 59_999) / 60_000
            );
        }

        return Math.toIntExact(
                remainingConsultationMinutes
                        + waitingPatientsAhead
                        * defaultConsultationDurationMinutes
        );
    }
}