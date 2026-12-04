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

import java.time.OffsetDateTime;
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

        long patientsAhead = 0;

        if (queueEntry.getStatus() == QueueEntryStatus.WAITING) {
            patientsAhead = queueEntryRepository
                    .countByDailyQueueIdAndQueueNumberLessThanAndStatusIn(
                            dailyQueue.getId(),
                            queueEntry.getQueueNumber(),
                            List.of(
                                    QueueEntryStatus.WAITING,
                                    QueueEntryStatus.IN_CONSULTATION
                            )
                    );
        }

        Integer currentlyServingQueueNumber =
                queueEntryRepository
                        .findFirstByDailyQueueIdAndStatusOrderByQueueNumberAsc(
                                dailyQueue.getId(),
                                QueueEntryStatus.IN_CONSULTATION
                        )
                        .map(DoctorQueueEntry::getQueueNumber)
                        .orElse(null);

        Integer estimatedWaitMinutes = calculateEstimatedWait(
                queueEntry.getStatus(),
                patientsAhead
        );

        return new PatientQueueStatusResponse(
                appointment.getId(),
                dailyQueue.getQueueDate(),
                queueEntry.getQueueNumber(),
                dailyQueue.getStatus(),
                queueEntry.getStatus(),
                patientsAhead,
                currentlyServingQueueNumber,
                estimatedWaitMinutes,
                queueEntry.getUpdatedAt()
        );
    }

    private Integer calculateEstimatedWait(
            QueueEntryStatus entryStatus,
            long patientsAhead
    ) {

        if (entryStatus != QueueEntryStatus.WAITING) {
            return 0;
        }

        return Math.toIntExact(
                patientsAhead * defaultConsultationDurationMinutes
        );
    }
}