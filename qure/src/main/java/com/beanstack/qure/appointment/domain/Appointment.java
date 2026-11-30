package com.beanstack.qure.appointment.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "appointments")
public class Appointment {

    @Id
    private UUID id;

    @Column(name = "patient_profile_id", nullable = false)
    private UUID patientProfileId;

    @Column(name = "doctor_profile_id", nullable = false)
    private UUID doctorProfileId;

    @Column(name = "start_at", nullable = false)
    private OffsetDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private OffsetDateTime endAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AppointmentStatus status;

    @Column(
            name = "consultation_fee",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal consultationFee;

    @Column(name = "rescheduled_to_appointment_id")
    private UUID rescheduledToAppointmentId;

    @Column(name = "reason_for_visit", length = 1000)
    private String reasonForVisit;

    @Column(name = "patient_notes", columnDefinition = "TEXT")
    private String patientNotes;

    @Column(name = "cancellation_reason", length = 1000)
    private String cancellationReason;

    @Column(name = "cancelled_by_user_id")
    private UUID cancelledByUserId;

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Appointment() {
    }

    public Appointment(
            UUID patientProfileId,
            UUID doctorProfileId,
            OffsetDateTime startAt,
            OffsetDateTime endAt,
            BigDecimal consultationFee,
            String reasonForVisit,
            String patientNotes
    ) {
        this.patientProfileId = patientProfileId;
        this.doctorProfileId = doctorProfileId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.consultationFee = consultationFee;
        this.reasonForVisit = reasonForVisit;
        this.patientNotes = patientNotes;
        this.status = AppointmentStatus.SCHEDULED;
    }

    @PrePersist
    protected void onCreate() {
        this.id = UUID.randomUUID();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void checkIn() {
        if (status != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException(
                    "Only scheduled appointments can be checked in"
            );
        }

        status = AppointmentStatus.CHECKED_IN;
    }

    public void startConsultation() {
        if (status != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException(
                    "Patient must be checked in before consultation"
            );
        }

        status = AppointmentStatus.IN_PROGRESS;
    }

    public void complete() {
        if (status != AppointmentStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Only ongoing consultations can be completed"
            );
        }

        status = AppointmentStatus.COMPLETED;
    }

    public void markNoShow() {
        if (status != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException(
                    "Only scheduled appointments can be marked as no-show"
            );
        }

        status = AppointmentStatus.NO_SHOW;
    }

    public void cancel(
            UUID cancelledByUserId,
            String reason,
            OffsetDateTime cancelledAt
    ) {
        if (status != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException(
                    "Only scheduled appointments can be cancelled"
            );
        }

        this.status = AppointmentStatus.CANCELLED;
        this.cancelledByUserId = cancelledByUserId;
        this.cancellationReason = reason;
        this.cancelledAt = cancelledAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPatientProfileId() {
        return patientProfileId;
    }

    public UUID getDoctorProfileId() {
        return doctorProfileId;
    }

    public OffsetDateTime getStartAt() {
        return startAt;
    }

    public OffsetDateTime getEndAt() {
        return endAt;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public String getReasonForVisit() {
        return reasonForVisit;
    }

    public String getPatientNotes() {
        return patientNotes;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public UUID getCancelledByUserId() {
        return cancelledByUserId;
    }

    public OffsetDateTime getCancelledAt() {
        return cancelledAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    public void markAsRescheduled(
            UUID newAppointmentId,
            UUID cancelledByUserId,
            OffsetDateTime cancelledAt
    ) {
        if (this.status != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException(
                    "Only scheduled appointments can be rescheduled"
            );
        }

        this.status = AppointmentStatus.CANCELLED;
        this.cancellationReason = "RESCHEDULED";
        this.cancelledByUserId = cancelledByUserId;
        this.cancelledAt = cancelledAt;
        this.rescheduledToAppointmentId = newAppointmentId;
    }

    public UUID getRescheduledToAppointmentId() {
        return rescheduledToAppointmentId;
    }

    public void setRescheduledToAppointmentId(UUID appointmentId) {
        this.rescheduledToAppointmentId = appointmentId;
    }
}