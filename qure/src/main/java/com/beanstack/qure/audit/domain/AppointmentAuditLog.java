package com.beanstack.qure.audit.domain;

import com.beanstack.qure.appointment.domain.AppointmentStatus;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "appointment_audit_logs")
public class AppointmentAuditLog {

    @Id
    private UUID id;

    @Column(name = "appointment_id", nullable = false)
    private UUID appointmentId;

    @Column(name = "actor_user_id", nullable = false)
    private UUID actorUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private AppointmentAuditEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private AppointmentStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 30)
    private AppointmentStatus newStatus;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "related_appointment_id")
    private UUID relatedAppointmentId;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    protected AppointmentAuditLog() {
    }

    public AppointmentAuditLog(
            UUID appointmentId,
            UUID actorUserId,
            AppointmentAuditEventType eventType,
            AppointmentStatus previousStatus,
            AppointmentStatus newStatus,
            String reason,
            UUID relatedAppointmentId,
            OffsetDateTime occurredAt
    ) {
        this.id = UUID.randomUUID();
        this.appointmentId = appointmentId;
        this.actorUserId = actorUserId;
        this.eventType = eventType;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.reason = reason;
        this.relatedAppointmentId = relatedAppointmentId;
        this.occurredAt = occurredAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAppointmentId() {
        return appointmentId;
    }

    public UUID getActorUserId() {
        return actorUserId;
    }

    public AppointmentAuditEventType getEventType() {
        return eventType;
    }

    public AppointmentStatus getPreviousStatus() {
        return previousStatus;
    }

    public AppointmentStatus getNewStatus() {
        return newStatus;
    }

    public String getReason() {
        return reason;
    }

    public UUID getRelatedAppointmentId() {
        return relatedAppointmentId;
    }

    public OffsetDateTime getOccurredAt() {
        return occurredAt;
    }
}