
package com.beanstack.qure.queue.application;

import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.queue.infrastructure.DoctorDailyQueueRepository;
import com.beanstack.qure.queue.infrastructure.DoctorQueueEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientQueueSubscriptionService {

    private final PatientProfileRepository patientProfileRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorQueueEntryRepository queueEntryRepository;
    private final DoctorDailyQueueRepository dailyQueueRepository;
    private final QueueSseConnectionManager connectionManager;

    @Transactional(readOnly = true)
    public SseEmitter subscribe(UUID patientUserId, UUID appointmentId) {

        var patient = patientProfileRepository.findByUserId(patientUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient profile not found"
                ));

        var appointment = appointmentRepository
                .findByIdAndPatientProfileId(appointmentId, patient.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Appointment not found"
                ));

        var queueEntry = queueEntryRepository.findByAppointmentId(appointment.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Queue entry not found for this appointment"
                ));

        var dailyQueue = dailyQueueRepository.findById(queueEntry.getDailyQueueId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Daily queue not found"
                ));

        return connectionManager.subscribe(dailyQueue.getId());
    }
}
