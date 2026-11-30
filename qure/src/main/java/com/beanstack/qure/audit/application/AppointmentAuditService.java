package com.beanstack.qure.audit.application;

import com.beanstack.qure.audit.domain.AppointmentAuditEventType;
import com.beanstack.qure.audit.domain.AppointmentAuditLog;
import com.beanstack.qure.audit.infrastructure.AppointmentAuditLogRepository;
import com.beanstack.qure.appointment.domain.AppointmentStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class AppointmentAuditService {

    private final AppointmentAuditLogRepository auditLogRepository;

    public AppointmentAuditService(
            AppointmentAuditLogRepository auditLogRepository
    ) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordEvent(
            UUID appointmentId,
            UUID actorUserId,
            AppointmentAuditEventType eventType,
            AppointmentStatus previousStatus,
            AppointmentStatus newStatus,
            String reason,
            UUID relatedAppointmentId,
            OffsetDateTime occurredAt
    ) {

        AppointmentAuditLog auditLog = new AppointmentAuditLog(
                appointmentId,
                actorUserId,
                eventType,
                previousStatus,
                newStatus,
                reason,
                relatedAppointmentId,
                occurredAt
        );

        auditLogRepository.save(auditLog);
    }
}