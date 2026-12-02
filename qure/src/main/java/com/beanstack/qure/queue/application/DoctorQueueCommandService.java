package com.beanstack.qure.queue.application;

import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.doctor.application.DoctorAppointmentLifecycleService;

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
public class DoctorQueueCommandService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final QueueEntryService queueEntryService;
    private final DoctorAppointmentLifecycleService appointmentLifecycleService;
    private final ZoneId clinicZoneId;

    @Transactional
    public void skipPatient(UUID doctorUserId, UUID entryId) {

        DoctorProfile doctorProfile = getApprovedDoctor(doctorUserId);

        queueEntryService.skipPatient(
                entryId,
                doctorProfile.getId(),
                OffsetDateTime.now(clinicZoneId)
        );
    }

    @Transactional
    public UUID callNextPatient(UUID doctorUserId) {

        DoctorProfile doctorProfile = getApprovedDoctor(doctorUserId);

        LocalDate today = LocalDate.now(clinicZoneId);

        UUID appointmentId = queueEntryService.getNextWaitingAppointmentId(
                doctorProfile.getId(),
                today
        );

        // The appointment lifecycle service performs the actual transition.
        appointmentLifecycleService.startConsultation(
                doctorUserId,
                appointmentId
        );

        return appointmentId;
    }

    private DoctorProfile getApprovedDoctor(UUID doctorUserId) {

        DoctorProfile doctorProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor profile not found"
                ));

        if (doctorProfile.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor profile is not approved"
            );
        }

        return doctorProfile;
    }
}