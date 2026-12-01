package com.beanstack.qure.queue.application;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.queue.domain.DoctorDailyQueue;
import com.beanstack.qure.queue.domain.DoctorQueueEntry;
import com.beanstack.qure.queue.infrastructure.DoctorDailyQueueRepository;
import com.beanstack.qure.queue.infrastructure.DoctorQueueEntryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Service
public class QueueEntryService {

    private final DoctorDailyQueueRepository dailyQueueRepository;
    private final DoctorQueueEntryRepository queueEntryRepository;
    private final ZoneId clinicZoneId;

    public QueueEntryService(
            DoctorDailyQueueRepository dailyQueueRepository,
            DoctorQueueEntryRepository queueEntryRepository,
            ZoneId clinicZoneId
    ) {
        this.dailyQueueRepository = dailyQueueRepository;
        this.queueEntryRepository = queueEntryRepository;
        this.clinicZoneId = clinicZoneId;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public DoctorQueueEntry createEntryForCheckIn(
            Appointment appointment,
            OffsetDateTime now
    ) {

        // Prevent duplicate queue entries if this operation is retried.
        var existingEntry = queueEntryRepository
                .findByAppointmentId(appointment.getId());

        if (existingEntry.isPresent()) {
            return existingEntry.get();
        }

        UUID doctorProfileId = appointment.getDoctorProfileId();

        // Queue date is based on the appointment's clinic-local date.
        LocalDate queueDate = appointment.getStartAt()
                .atZoneSameInstant(clinicZoneId)
                .toLocalDate();

        // Create the daily queue if it does not already exist.
        dailyQueueRepository.createDailyQueueIfAbsent(
                UUID.randomUUID(),
                doctorProfileId,
                queueDate,
                now
        );

        // Lock the daily queue before allocating a number.
        DoctorDailyQueue dailyQueue = dailyQueueRepository
                .findByDoctorAndDateForUpdate(
                        doctorProfileId,
                        queueDate
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Unable to create or retrieve the daily queue"
                ));

        // Allocate the next sequential queue number.
        int queueNumber = dailyQueue.allocateNextQueueNumber(now);

        dailyQueueRepository.save(dailyQueue);

        // Create the patient's queue entry.
        DoctorQueueEntry entry = new DoctorQueueEntry(
                dailyQueue.getId(),
                appointment.getId(),
                queueNumber,
                now
        );

        return queueEntryRepository.saveAndFlush(entry);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void startConsultationForAppointment(
            UUID appointmentId,
            OffsetDateTime now
    ) {
        DoctorQueueEntry entry = queueEntryRepository
                .findByAppointmentIdForUpdate(appointmentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Queue entry not found for checked-in appointment"
                ));

        entry.startConsultation(now);
        queueEntryRepository.saveAndFlush(entry);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void completeConsultationForAppointment(
            UUID appointmentId,
            OffsetDateTime now
    ) {
        DoctorQueueEntry entry = queueEntryRepository
                .findByAppointmentIdForUpdate(appointmentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Queue entry not found for appointment in consultation"
                ));

        entry.complete(now);
        queueEntryRepository.saveAndFlush(entry);
    }
}