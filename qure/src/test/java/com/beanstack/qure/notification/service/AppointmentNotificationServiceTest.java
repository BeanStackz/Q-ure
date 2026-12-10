package com.beanstack.qure.notification.service;

import com.beanstack.qure.notification.application.NotificationOutboxService;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AppointmentNotificationServiceTest {

    private final NotificationOutboxService outboxService =
            mock(NotificationOutboxService.class);
    private final AppointmentNotificationService service =
            new AppointmentNotificationService(
                    outboxService,
                    ZoneId.of("Asia/Kolkata")
            );

    @Test
    void enqueuesBookingConfirmationWithTemplatePayload() {
        UUID appointmentId = UUID.randomUUID();
        UUID patientUserId = UUID.randomUUID();
        OffsetDateTime start =
                OffsetDateTime.parse("2026-12-07T16:30:00+05:30");

        service.bookingConfirmation(
                appointmentId,
                patientUserId,
                "patient@example.com",
                "Patient Name",
                "Doctor Name",
                start
        );

        verify(outboxService).enqueueEmail(
                "APPOINTMENT_BOOKED",
                "appointment:booked:" + appointmentId,
                patientUserId,
                "patient@example.com",
                "APPOINTMENT_BOOKING_CONFIRMATION",
                "Appointment Booking Confirmed",
                Map.of(
                        "patientName", "Patient Name",
                        "doctorName", "Doctor Name",
                        "appointmentTime", "07 Dec 2026, 04:30 PM"
                )
        );
    }

    @Test
    void enqueuesCancellationAndRescheduleWithTheirMatchingTemplates() {
        UUID appointmentId = UUID.randomUUID();
        UUID patientUserId = UUID.randomUUID();
        OffsetDateTime oldStart =
                OffsetDateTime.parse("2026-12-07T16:30:00+05:30");
        OffsetDateTime newStart =
                OffsetDateTime.parse("2026-12-08T17:00:00+05:30");

        service.cancellationConfirmation(
                appointmentId,
                patientUserId,
                "patient@example.com",
                "Patient Name",
                "Doctor Name",
                oldStart
        );
        service.rescheduleConfirmation(
                appointmentId,
                patientUserId,
                "patient@example.com",
                "Patient Name",
                "Doctor Name",
                oldStart,
                newStart
        );

        verify(outboxService).enqueueEmail(
                "APPOINTMENT_CANCELLED",
                "appointment:cancelled:" + appointmentId,
                patientUserId,
                "patient@example.com",
                "APPOINTMENT_CANCELLATION",
                "Appointment Cancelled",
                Map.of(
                        "patientName", "Patient Name",
                        "doctorName", "Doctor Name",
                        "appointmentTime", "07 Dec 2026, 04:30 PM"
                )
        );
        verify(outboxService).enqueueEmail(
                "APPOINTMENT_RESCHEDULED",
                "appointment:rescheduled:" + appointmentId,
                patientUserId,
                "patient@example.com",
                "APPOINTMENT_RESCHEDULED",
                "Appointment Rescheduled",
                Map.of(
                        "patientName", "Patient Name",
                        "doctorName", "Doctor Name",
                        "oldAppointmentTime", "07 Dec 2026, 04:30 PM",
                        "newAppointmentTime", "08 Dec 2026, 05:00 PM"
                )
        );
    }

    @Test
    void enqueuesAppointmentReminderWithEventTypeAndDeterministicKey() {
        UUID appointmentId = UUID.randomUUID();
        UUID patientUserId = UUID.randomUUID();
        OffsetDateTime start =
                OffsetDateTime.parse("2026-12-07T16:30:00+05:30");

        service.appointmentReminder(
                appointmentId,
                patientUserId,
                "patient@example.com",
                "Patient Name",
                "Doctor Name",
                start,
                "24_HOURS"
        );

        verify(outboxService).enqueueEmail(
                "APPOINTMENT_REMINDER",
                "appointment:reminder:24h:" + appointmentId,
                patientUserId,
                "patient@example.com",
                "APPOINTMENT_REMINDER",
                "Upcoming Appointment Reminder",
                Map.of(
                        "appointmentId", appointmentId.toString(),
                        "appointmentStartAt", start.toString(),
                        "patientName", "Patient Name",
                        "doctorName", "Doctor Name",
                        "appointmentTime", "07 Dec 2026, 04:30 PM",
                        "reminderType", "24-hour reminder"
                )
        );
    }

    @Test
    void formatsReminderTimeInClinicTimezoneWhenTimestampIsUtc() {
        UUID appointmentId = UUID.randomUUID();
        UUID patientUserId = UUID.randomUUID();
        OffsetDateTime start =
                OffsetDateTime.parse("2026-12-07T03:30:00Z");

        service.appointmentReminder(
                appointmentId,
                patientUserId,
                "patient@example.com",
                "Patient Name",
                "Doctor Name",
                start,
                "24_HOURS"
        );

        verify(outboxService).enqueueEmail(
                "APPOINTMENT_REMINDER",
                "appointment:reminder:24h:" + appointmentId,
                patientUserId,
                "patient@example.com",
                "APPOINTMENT_REMINDER",
                "Upcoming Appointment Reminder",
                Map.of(
                        "appointmentId", appointmentId.toString(),
                        "appointmentStartAt", start.toString(),
                        "patientName", "Patient Name",
                        "doctorName", "Doctor Name",
                        "appointmentTime", "07 Dec 2026, 09:00 AM",
                        "reminderType", "24-hour reminder"
                )
        );
    }
}
