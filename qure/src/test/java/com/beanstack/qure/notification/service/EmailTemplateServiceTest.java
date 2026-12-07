package com.beanstack.qure.notification.service;

import com.beanstack.qure.notification.provider.EmailMessage;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailTemplateServiceTest {

    private final EmailTemplateService service = new EmailTemplateService();

    @Test
    void rendersAndEscapesBookingConfirmation() {
        EmailMessage message = service.renderEmail(
                "APPOINTMENT_BOOKING_CONFIRMATION",
                Map.of(
                        "patientName", "<Patient>",
                        "doctorName", "Dr. A & B",
                        "appointmentTime", "07 Dec 2026, 04:00 PM"
                ),
                "patient@example.com",
                "Booking confirmed"
        );

        assertEquals("patient@example.com", message.recipient());
        assertEquals("Booking confirmed", message.subject());
        assertTrue(message.htmlContent().contains("&lt;Patient&gt;"));
        assertTrue(message.htmlContent().contains("Dr. A &amp; B"));
        assertTrue(message.textContent().contains("Dr. A & B"));
    }

    @Test
    void rendersCancellationAndRescheduleDetails() {
        EmailMessage cancellation = service.renderEmail(
                "APPOINTMENT_CANCELLATION",
                Map.of(
                        "patientName", "Patient",
                        "doctorName", "Doctor",
                        "appointmentTime", "07 Dec 2026, 04:00 PM"
                ),
                "patient@example.com",
                "Cancelled"
        );
        EmailMessage reschedule = service.renderEmail(
                "APPOINTMENT_RESCHEDULED",
                Map.of(
                        "patientName", "Patient",
                        "doctorName", "Doctor",
                        "oldAppointmentTime", "07 Dec 2026, 04:00 PM",
                        "newAppointmentTime", "08 Dec 2026, 04:00 PM"
                ),
                "patient@example.com",
                "Rescheduled"
        );

        assertTrue(cancellation.htmlContent().contains("Appointment Cancelled"));
        assertTrue(cancellation.textContent().contains("07 Dec 2026, 04:00 PM"));
        assertTrue(reschedule.htmlContent().contains("Appointment Rescheduled"));
        assertTrue(reschedule.textContent().contains("08 Dec 2026, 04:00 PM"));
    }
}
