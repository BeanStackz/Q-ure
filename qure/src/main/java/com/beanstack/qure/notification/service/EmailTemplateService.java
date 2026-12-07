package com.beanstack.qure.notification.service;

import java.util.Map;
import org.springframework.stereotype.Service;

import com.beanstack.qure.notification.provider.EmailMessage;

@Service
public class EmailTemplateService {

    public String verificationEmail(String verificationUrl) {

        return """
                <!DOCTYPE html>
                <html>
                <body style="font-family:Arial,sans-serif;color:#263238">
                    <h2>Verify your email address</h2>

                    <p>
                        Welcome to Patient Booking.
                        Please verify your email address to activate
                        your account.
                    </p>

                    <a href="%s"
                       style="display:inline-block;padding:12px 20px;
                       background:#1677ff;color:white;
                       text-decoration:none;border-radius:6px">
                        Verify Email
                    </a>

                    <p>This link expires after 24 hours.</p>
                    <p>If you did not create this account, ignore this email.</p>
                </body>
                </html>
                """.formatted(escapeHtml(verificationUrl));
    }

    public String passwordResetEmail(String resetUrl) {

        return """
                <!DOCTYPE html>
                <html>
                <body style="font-family:Arial,sans-serif;color:#263238">
                    <h2>Password reset request</h2>

                    <p>
                        We received a request to reset your password.
                    </p>

                    <a href="%s"
                       style="display:inline-block;padding:12px 20px;
                       background:#1677ff;color:white;
                       text-decoration:none;border-radius:6px">
                        Reset Password
                    </a>

                    <p>This link expires after 15 minutes.</p>
                    <p>If you did not request this, ignore this email.</p>
                </body>
                </html>
                """.formatted(escapeHtml(resetUrl));
    }

    private String escapeHtml(Object value) {
        if (value == null) {
            return "";
        }

        return value
                .toString()
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }

    public EmailMessage renderEmail(
            String templateKey,
            Map<String, Object> payload,
            String recipient,
            String subject
    ) {

        return switch (templateKey) {
            case "APPOINTMENT_BOOKING_CONFIRMATION" ->
                    appointmentBookingConfirmation(
                            payload,
                            recipient,
                            subject
                    );
            case "APPOINTMENT_CANCELLATION" ->
                    appointmentCancellation(payload, recipient, subject);
            case "APPOINTMENT_RESCHEDULED" ->
                    appointmentRescheduled(payload, recipient, subject);
            case "APPOINTMENT_REMINDER" ->
                    appointmentReminder(payload, recipient, subject);

            default -> throw new IllegalArgumentException(
                    "Unsupported email template: " + templateKey
            );
        };
    }

    private EmailMessage appointmentBookingConfirmation(
            Map<String, Object> payload,
            String recipient,
            String subject
    ) {
        String patientName = plainText(payload.get("patientName"));
        String doctorName = plainText(payload.get("doctorName"));
        String appointmentTime = plainText(payload.get("appointmentTime"));

        String html = """
                <h2>Appointment Confirmed</h2>
                <p>Hello %s,</p>
                <p>Your appointment has been successfully booked.</p>
                <p><strong>Doctor:</strong> %s</p>
                <p><strong>Date and time:</strong> %s</p>
                <p>Please arrive a little early for your appointment.</p>
                """.formatted(
                escapeHtml(patientName),
                escapeHtml(doctorName),
                escapeHtml(appointmentTime)
        );

        String text = """
                Hello %s,

                Your appointment has been confirmed.

                Doctor: %s
                Date and time: %s

                Please arrive a little early.
                """.formatted(patientName, doctorName, appointmentTime);

        return new EmailMessage(recipient, subject, html, text);
    }

    private EmailMessage appointmentCancellation(
            Map<String, Object> payload,
            String recipient,
            String subject
    ) {
        String patientName = plainText(payload.get("patientName"));
        String doctorName = plainText(payload.get("doctorName"));
        String appointmentTime = plainText(payload.get("appointmentTime"));

        String html = """
                <h2>Appointment Cancelled</h2>
                <p>Hello %s,</p>
                <p>Your appointment has been cancelled successfully.</p>
                <p><strong>Doctor:</strong> %s</p>
                <p><strong>Previous appointment:</strong> %s</p>
                """.formatted(
                escapeHtml(patientName),
                escapeHtml(doctorName),
                escapeHtml(appointmentTime)
        );

        String text = """
                Hello %s,

                Your appointment has been cancelled.

                Doctor: %s
                Previous appointment: %s
                """.formatted(patientName, doctorName, appointmentTime);

        return new EmailMessage(recipient, subject, html, text);
    }

    private EmailMessage appointmentRescheduled(
            Map<String, Object> payload,
            String recipient,
            String subject
    ) {
        String patientName = plainText(payload.get("patientName"));
        String doctorName = plainText(payload.get("doctorName"));
        String oldTime = plainText(payload.get("oldAppointmentTime"));
        String newTime = plainText(payload.get("newAppointmentTime"));

        String html = """
                <h2>Appointment Rescheduled</h2>
                <p>Hello %s,</p>
                <p>Your appointment has been successfully rescheduled.</p>
                <p><strong>Doctor:</strong> %s</p>
                <p><strong>Previous time:</strong> %s</p>
                <p><strong>New time:</strong> %s</p>
                """.formatted(
                escapeHtml(patientName),
                escapeHtml(doctorName),
                escapeHtml(oldTime),
                escapeHtml(newTime)
        );

        String text = """
                Hello %s,

                Your appointment has been rescheduled.

                Doctor: %s
                Previous time: %s
                New time: %s
                """.formatted(patientName, doctorName, oldTime, newTime);

        return new EmailMessage(recipient, subject, html, text);
    }

    private String plainText(Object value) {
        return value == null ? "" : value.toString();
    }

	private EmailMessage appointmentReminder(
			Map<String, Object> payload,
			String recipient,
			String subject
	) {
		String patientName = plainText(payload.get("patientName"));
		String doctorName = plainText(payload.get("doctorName"));
		String appointmentTime = plainText(payload.get("appointmentTime"));
		String reminderType = plainText(payload.get("reminderType"));

		String html = """
				<h2>Appointment Reminder</h2>
				<p>Hello %s,</p>
				<p>This is a reminder about your upcoming appointment.</p>
				<p><strong>Doctor:</strong> %s</p>
				<p><strong>Date and time:</strong> %s</p>
				<p><strong>Reminder:</strong> %s</p>
				<p>Please arrive a little early for your appointment.</p>
				""".formatted(
				escapeHtml(patientName),
				escapeHtml(doctorName),
				escapeHtml(appointmentTime),
				escapeHtml(reminderType)
		);

		String text = """
				Hello %s,

				This is a reminder about your upcoming appointment.

				Doctor: %s
				Date and time: %s
				Reminder: %s

				Please arrive a little early.
				""".formatted(
				patientName,
				doctorName,
				appointmentTime,
				reminderType
		);

		return new EmailMessage(recipient, subject, html, text);
	}

}