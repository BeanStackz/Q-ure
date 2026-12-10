package com.beanstack.qure.notification.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.beanstack.qure.notification.application.NotificationOutboxService;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppointmentNotificationService {

    private final NotificationOutboxService notificationOutboxService;
    private final ZoneId clinicZoneId;

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMM yyyy, hh:mm a",
                    Locale.ENGLISH
            );

    public void bookingConfirmation(
            UUID appointmentId,
            UUID patientUserId,
            String patientEmail,
            String patientName,
            String doctorName,
            OffsetDateTime appointmentStart
    ) {
        String appointmentTime = formatTime(appointmentStart);

        notificationOutboxService.enqueueEmail(
                "APPOINTMENT_BOOKED",
                "appointment:booked:" + appointmentId,
                patientUserId,
                patientEmail,
                "APPOINTMENT_BOOKING_CONFIRMATION",
                "Appointment Booking Confirmed",
                Map.of(
                        "patientName", patientName,
                        "doctorName", doctorName,
                        "appointmentTime", appointmentTime
                )
        );
    }

    public void cancellationConfirmation(
            UUID appointmentId,
            UUID patientUserId,
            String patientEmail,
            String patientName,
            String doctorName,
            OffsetDateTime appointmentStart
    ) {
        notificationOutboxService.enqueueEmail(
                "APPOINTMENT_CANCELLED",
                "appointment:cancelled:" + appointmentId,
                patientUserId,
                patientEmail,
                "APPOINTMENT_CANCELLATION",
                "Appointment Cancelled",
                Map.of(
                        "patientName", patientName,
                        "doctorName", doctorName,
                        "appointmentTime", formatTime(appointmentStart)
                )
        );
    }

    public void rescheduleConfirmation(
            UUID appointmentId,
            UUID patientUserId,
            String patientEmail,
            String patientName,
            String doctorName,
            OffsetDateTime oldStart,
            OffsetDateTime newStart
    ) {
        notificationOutboxService.enqueueEmail(
                "APPOINTMENT_RESCHEDULED",
                "appointment:rescheduled:" + appointmentId,
                patientUserId,
                patientEmail,
                "APPOINTMENT_RESCHEDULED",
                "Appointment Rescheduled",
                Map.of(
                        "patientName", patientName,
                        "doctorName", doctorName,
                        "oldAppointmentTime", formatTime(oldStart),
                        "newAppointmentTime", formatTime(newStart)
                )
        );
    }

    public void appointmentReminder(
            UUID appointmentId,
            UUID patientUserId,
            String patientEmail,
            String patientName,
            String doctorName,
            OffsetDateTime appointmentStart,
            String reminderType
    ) {
        String reminderKey;
        String reminderLabel;

        switch (reminderType) {
            case "24_HOURS" -> {
                reminderKey = "appointment:reminder:24h:" + appointmentId;
                reminderLabel = "24-hour reminder";
            }
            case "2_HOURS" -> {
                reminderKey = "appointment:reminder:2h:" + appointmentId;
                reminderLabel = "2-hour reminder";
            }
            default -> throw new IllegalArgumentException(
                    "Unsupported appointment reminder type: " + reminderType
            );
        }

        notificationOutboxService.enqueueEmail(
                "APPOINTMENT_REMINDER",
                reminderKey,
                patientUserId,
                patientEmail,
                "APPOINTMENT_REMINDER",
                "Upcoming Appointment Reminder",
                Map.of(
                        "appointmentId", appointmentId.toString(),
                        "appointmentStartAt", appointmentStart.toString(),
                        "patientName", patientName,
                        "doctorName", doctorName,
                        "appointmentTime", formatTime(appointmentStart),
                        "reminderType", reminderLabel
                )
        );
    }

    public void suppressPendingReminders(UUID appointmentId) {
        notificationOutboxService.cancelPendingAppointmentReminders(
                appointmentId
        );
    }

    private String formatTime(OffsetDateTime dateTime) {
        return dateTime.atZoneSameInstant(clinicZoneId).format(DISPLAY_FORMAT);
    }
}