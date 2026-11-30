package com.beanstack.qure.audit.application;

import com.beanstack.qure.audit.api.dto.AppointmentAuditPageResponse;
import com.beanstack.qure.audit.api.dto.AppointmentAuditResponse;
import com.beanstack.qure.audit.domain.AppointmentAuditLog;
import com.beanstack.qure.audit.infrastructure.AppointmentAuditLogRepository;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.appointment.exception.AppointmentNotFoundException;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AppointmentAuditQueryService {

    private final AppointmentAuditLogRepository auditLogRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;

    public AppointmentAuditQueryService(
            AppointmentAuditLogRepository auditLogRepository,
            AppointmentRepository appointmentRepository,
            PatientProfileRepository patientProfileRepository,
            DoctorProfileRepository doctorProfileRepository
    ) {
        this.auditLogRepository = auditLogRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorProfileRepository = doctorProfileRepository;
    }

    @Transactional(readOnly = true)
    public AppointmentAuditPageResponse getPatientAppointmentHistory(
            UUID patientUserId,
            UUID appointmentId,
            int page,
            int size
    ) {
        validatePagination(page, size);

        var patientProfile = patientProfileRepository
                .findByUserId(patientUserId)
                .orElseThrow(AppointmentNotFoundException::new);

        // Verify that this appointment belongs to the authenticated patient.
        appointmentRepository
                .findByIdAndPatientProfileId(
                        appointmentId,
                        patientProfile.getId()
                )
                .orElseThrow(AppointmentNotFoundException::new);

        Page<AppointmentAuditLog> auditPage =
                auditLogRepository
                        .findAllByAppointmentIdOrderByOccurredAtDesc(
                                appointmentId,
                                PageRequest.of(page, size)
                        );

        return toPageResponse(auditPage);
    }

    @Transactional(readOnly = true)
    public AppointmentAuditPageResponse getDoctorAppointmentHistory(
            UUID doctorUserId,
            UUID appointmentId,
            int page,
            int size
    ) {
        validatePagination(page, size);

        var doctorProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(AppointmentNotFoundException::new);

        // Verify that this appointment belongs to the authenticated doctor.
        appointmentRepository
                .findByIdAndDoctorProfileId(
                        appointmentId,
                        doctorProfile.getId()
                )
                .orElseThrow(AppointmentNotFoundException::new);

        Page<AppointmentAuditLog> auditPage =
                auditLogRepository
                        .findAllByAppointmentIdOrderByOccurredAtDesc(
                                appointmentId,
                                PageRequest.of(page, size)
                        );

        return toPageResponse(auditPage);
    }

    private AppointmentAuditPageResponse toPageResponse(
            Page<AppointmentAuditLog> auditPage
    ) {
        return new AppointmentAuditPageResponse(
                auditPage.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList(),
                auditPage.getNumber(),
                auditPage.getSize(),
                auditPage.getTotalElements(),
                auditPage.getTotalPages(),
                auditPage.isFirst(),
                auditPage.isLast()
        );
    }

    private AppointmentAuditResponse toResponse(
            AppointmentAuditLog auditLog
    ) {
        return new AppointmentAuditResponse(
                auditLog.getId(),
                auditLog.getAppointmentId(),
                auditLog.getActorUserId(),
                auditLog.getEventType(),
                auditLog.getPreviousStatus(),
                auditLog.getNewStatus(),
                auditLog.getReason(),
                auditLog.getRelatedAppointmentId(),
                auditLog.getOccurredAt()
        );
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50"
            );
        }
    }
}