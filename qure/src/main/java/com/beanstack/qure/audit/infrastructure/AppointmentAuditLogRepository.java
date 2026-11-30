package com.beanstack.qure.audit.infrastructure;

import com.beanstack.qure.audit.domain.AppointmentAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AppointmentAuditLogRepository
        extends JpaRepository<AppointmentAuditLog, UUID> {

    Page<AppointmentAuditLog> findAllByAppointmentIdOrderByOccurredAtDesc(
            UUID appointmentId,
            Pageable pageable
    );

    List<AppointmentAuditLog> findAllByAppointmentIdOrderByOccurredAtAsc(
            UUID appointmentId
    );

    Page<AppointmentAuditLog> findAllByActorUserIdOrderByOccurredAtDesc(
            UUID actorUserId,
            Pageable pageable
    );
}