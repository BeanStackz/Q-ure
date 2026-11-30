package com.beanstack.qure.appointment.application;

import com.beanstack.qure.appointment.api.dto.AppointmentPageResponse;
import com.beanstack.qure.appointment.api.dto.AppointmentResponse;
import com.beanstack.qure.appointment.exception.AppointmentNotFoundException;
import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;

import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
public class PatientAppointmentService {

    private static final int MAX_PAGE_SIZE = 50;

    private final AppointmentRepository appointmentRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final ZoneId clinicZoneId;

    public PatientAppointmentService(
            AppointmentRepository appointmentRepository,
            PatientProfileRepository patientProfileRepository,
            ZoneId clinicZoneId
    ) {
        this.appointmentRepository = appointmentRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.clinicZoneId = clinicZoneId;
    }

    @Transactional(readOnly = true)
    public AppointmentPageResponse getAppointments(
            UUID patientUserId,
            AppointmentStatus status,
            int page,
            int size
    ) {
        validatePagination(page, size);

        UUID patientProfileId = getPatientProfileId(patientUserId);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "startAt")
        );

        Page<Appointment> appointments;

        if (status != null) {
            appointments =
                    appointmentRepository
                            .findAllByPatientProfileIdAndStatusOrderByStartAtDesc(
                                    patientProfileId,
                                    status,
                                    pageable
                            );
        } else {
            appointments =
                    appointmentRepository
                            .findAllByPatientProfileIdOrderByStartAtDesc(
                                    patientProfileId,
                                    pageable
                            );
        }

        return toPageResponse(appointments);
    }

    @Transactional(readOnly = true)
    public AppointmentPageResponse getUpcomingAppointments(
            UUID patientUserId,
            int page,
            int size
    ) {
        validatePagination(page, size);

        UUID patientProfileId = getPatientProfileId(patientUserId);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "startAt")
        );

        Page<Appointment> appointments =
                appointmentRepository
                        .findAllByPatientProfileIdAndStatusInAndStartAtGreaterThanEqualOrderByStartAtAsc(
                                patientProfileId,
                                List.of(
                                        AppointmentStatus.SCHEDULED,
                                        AppointmentStatus.CHECKED_IN
                                ),
                                OffsetDateTime.now(clinicZoneId),
                                pageable
                        );

        return toPageResponse(appointments);
    }

    @Transactional(readOnly = true)
    public AppointmentPageResponse getAppointmentHistory(
            UUID patientUserId,
            AppointmentStatus status,
            int page,
            int size
    ) {
        validatePagination(page, size);

        UUID patientProfileId = getPatientProfileId(patientUserId);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "startAt")
        );

        Page<Appointment> appointments;

        if (status != null) {
            appointments =
                    appointmentRepository
                            .findAllByPatientProfileIdAndStatusAndStartAtLessThanOrderByStartAtDesc(
                                    patientProfileId,
                                    status,
                                    OffsetDateTime.now(clinicZoneId),
                                    pageable
                            );
        } else {
            appointments =
                    appointmentRepository
                            .findAllByPatientProfileIdAndStartAtLessThanOrderByStartAtDesc(
                                    patientProfileId,
                                    OffsetDateTime.now(clinicZoneId),
                                    pageable
                            );
        }

        return toPageResponse(appointments);
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointmentDetails(
            UUID patientUserId,
            UUID appointmentId
    ) {
        UUID patientProfileId = getPatientProfileId(patientUserId);

        Appointment appointment =
                appointmentRepository
                        .findByIdAndPatientProfileId(
                                appointmentId,
                                patientProfileId
                        )
                        .orElseThrow(() -> new AppointmentNotFoundException(
                                "Appointment not found"
                        ));

        return toResponse(appointment);
    }

    private UUID getPatientProfileId(UUID patientUserId) {
        PatientProfile profile =
                patientProfileRepository.findByUserId(patientUserId)
                        .orElseThrow(() -> new AppointmentNotFoundException(
                                "Patient profile not found"
                        ));

        return profile.getId();
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50"
            );
        }
    }

    private AppointmentPageResponse toPageResponse(
            Page<Appointment> appointments
    ) {
        return new AppointmentPageResponse(
                appointments.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList(),
                appointments.getNumber(),
                appointments.getSize(),
                appointments.getTotalElements(),
                appointments.getTotalPages(),
                appointments.isFirst(),
                appointments.isLast()
        );
    }

    private AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getPatientProfileId(),
                appointment.getDoctorProfileId(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getStatus(),
                appointment.getConsultationFee(),
                appointment.getReasonForVisit(),
                appointment.getPatientNotes(),
                appointment.getCreatedAt()
        );
    }
}