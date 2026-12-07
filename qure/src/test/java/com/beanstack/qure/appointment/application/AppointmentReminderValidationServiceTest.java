package com.beanstack.qure.appointment.application;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AppointmentReminderValidationServiceTest {

    private final AppointmentRepository appointmentRepository =
            mock(AppointmentRepository.class);
    private final AppointmentReminderValidationService service =
            new AppointmentReminderValidationService(appointmentRepository);

    @Test
    void acceptsScheduledAppointmentAtOriginalStartTime() {
        UUID appointmentId = UUID.randomUUID();
        OffsetDateTime startAt =
                OffsetDateTime.parse("2026-12-08T10:30:00+05:30");
        Appointment appointment = mock(Appointment.class);

        when(appointmentRepository.findById(appointmentId))
                .thenReturn(Optional.of(appointment));
        when(appointment.getStatus()).thenReturn(AppointmentStatus.SCHEDULED);
        when(appointment.getStartAt()).thenReturn(startAt);

        assertTrue(service.isReminderValid(payload(appointmentId, startAt)));
    }

    @Test
    void rejectsAppointmentThatWasCancelledOrMoved() {
        UUID appointmentId = UUID.randomUUID();
        OffsetDateTime originalStart =
                OffsetDateTime.parse("2026-12-08T10:30:00+05:30");
        Appointment appointment = mock(Appointment.class);

        when(appointmentRepository.findById(appointmentId))
                .thenReturn(Optional.of(appointment));
        when(appointment.getStatus()).thenReturn(AppointmentStatus.CANCELLED);
        when(appointment.getStartAt()).thenReturn(originalStart);

        assertFalse(service.isReminderValid(payload(
                appointmentId,
                originalStart
        )));

        when(appointment.getStatus()).thenReturn(AppointmentStatus.SCHEDULED);
        when(appointment.getStartAt()).thenReturn(originalStart.plusHours(1));

        assertFalse(service.isReminderValid(payload(
                appointmentId,
                originalStart
        )));
    }

    @Test
    void rejectsMissingAppointmentsAndMalformedPayloadValues() {
        UUID appointmentId = UUID.randomUUID();
        OffsetDateTime startAt =
                OffsetDateTime.parse("2026-12-08T10:30:00+05:30");

        when(appointmentRepository.findById(appointmentId))
                .thenReturn(Optional.empty());

        assertFalse(service.isReminderValid(payload(appointmentId, startAt)));
        assertFalse(service.isReminderValid(Map.of(
                "appointmentId", "not-a-uuid",
                "appointmentStartAt", startAt.toString()
        )));
        assertFalse(service.isReminderValid(Map.of(
                "appointmentId", appointmentId.toString(),
                "appointmentStartAt", "not-a-date"
        )));
        assertFalse(service.isReminderValid(Map.of()));
        assertFalse(service.isReminderValid(null));
    }

    private Map<String, Object> payload(
            UUID appointmentId,
            OffsetDateTime startAt
    ) {
        return Map.of(
                "appointmentId", appointmentId.toString(),
                "appointmentStartAt", startAt.toString()
        );
    }
}
