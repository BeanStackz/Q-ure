package com.beanstack.qure.doctor.api.dto;

import com.beanstack.qure.appointment.domain.AppointmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DoctorAppointmentResponse(

        UUID id,

        UUID patientProfileId,

        String patientName,

        String patientPhoneNumber,

        OffsetDateTime startAt,

        OffsetDateTime endAt,

        AppointmentStatus status,

        BigDecimal consultationFee,

        String reasonForVisit,

        String patientNotes,

        String cancellationReason,

        OffsetDateTime cancelledAt,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {}