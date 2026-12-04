package com.beanstack.qure.queue.application;

import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.queue.domain.DoctorDailyQueue;
import com.beanstack.qure.queue.domain.QueueEntryStatus;
import com.beanstack.qure.queue.domain.QueueStatus;
import com.beanstack.qure.queue.infrastructure.DoctorDailyQueueRepository;
import com.beanstack.qure.queue.infrastructure.DoctorQueueEntryRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DoctorQueueManagementService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final DoctorDailyQueueRepository dailyQueueRepository;
    private final DoctorQueueEntryRepository queueEntryRepository;
    private final ZoneId clinicZoneId;
    private final QueueEventPublisher queueEventPublisher;

    @Transactional
    public void closeQueue(UUID doctorUserId) {

        DoctorProfile doctor = getApprovedDoctor(doctorUserId);

        LocalDate today = LocalDate.now(clinicZoneId);

        DoctorDailyQueue dailyQueue = dailyQueueRepository
                .findByDoctorAndDateForUpdate(doctor.getId(), today)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Today's queue does not exist"
                ));

        if (dailyQueue.getStatus() == QueueStatus.CLOSED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Queue is already closed"
            );
        }

        long activeConsultations =
                queueEntryRepository.countByDailyQueueIdAndStatus(
                        dailyQueue.getId(),
                        QueueEntryStatus.IN_CONSULTATION
                );

        if (activeConsultations > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot close queue while a consultation is in progress"
            );
        }

        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);
        dailyQueue.close(now);

        dailyQueueRepository.save(dailyQueue);
        queueEventPublisher.publish(
                dailyQueue.getId(),
                dailyQueue.getDoctorProfileId(),
                now
        );
    }

    @Transactional
    public void reopenQueue(UUID doctorUserId) {

        DoctorProfile doctor = getApprovedDoctor(doctorUserId);

        LocalDate today = LocalDate.now(clinicZoneId);

        DoctorDailyQueue dailyQueue = dailyQueueRepository
                .findByDoctorAndDateForUpdate(doctor.getId(), today)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Today's queue does not exist"
                ));

        if (dailyQueue.getStatus() == QueueStatus.OPEN) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Queue is already open"
            );
        }

        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);
        dailyQueue.reopen(now);

        dailyQueueRepository.save(dailyQueue);
        queueEventPublisher.publish(
                dailyQueue.getId(),
                dailyQueue.getDoctorProfileId(),
                now
        );
    }

    private DoctorProfile getApprovedDoctor(UUID doctorUserId) {

        DoctorProfile doctor = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor profile not found"
                ));

        if (doctor.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor profile is not approved"
            );
        }

        return doctor;
    }
}