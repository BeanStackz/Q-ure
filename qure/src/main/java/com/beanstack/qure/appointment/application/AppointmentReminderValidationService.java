package com.beanstack.qure.appointment.application;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppointmentReminderValidationService {

    private final AppointmentRepository appointmentRepository;

    @Transactional(readOnly = true)
    public boolean isReminderValid(Map<String, Object> payload) {
        if (payload == null) {
            return false;
        }

        Object appointmentIdValue = payload.get("appointmentId");
        Object appointmentStartValue = payload.get("appointmentStartAt");

        if (appointmentIdValue == null || appointmentStartValue == null) {
            return false;
        }

        try {
            UUID appointmentId = UUID.fromString(
                    appointmentIdValue.toString()
            );
            OffsetDateTime originalStartAt = OffsetDateTime.parse(
                    appointmentStartValue.toString()
            );

            Appointment appointment = appointmentRepository
                    .findById(appointmentId)
                    .orElse(null);

            return appointment != null
                    && appointment.getStatus() == AppointmentStatus.SCHEDULED
                    && appointment.getStartAt() != null
                    && appointment.getStartAt().isEqual(originalStartAt);
        } catch (IllegalArgumentException | DateTimeException exception) {
            return false;
        }
    }
}
