package com.beanstack.qure.notification.service;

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

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
    
    public EmailMessage renderEmail(
            String templateKey,
            java.util.Map<String, Object> payload,
            String recipient,
            String subject
    ) {

        return switch (templateKey) {

            case "APPOINTMENT_BOOKING_CONFIRMATION" -> {

                String patientName = escapeHtml(
                        String.valueOf(payload.get("patientName"))
                );

                String doctorName = escapeHtml(
                        String.valueOf(payload.get("doctorName"))
                );

                String appointmentDate = escapeHtml(
                        String.valueOf(payload.get("appointmentStartAt"))
                );

                String html = """
                        <!DOCTYPE html>
                        <html>
                        <body style="font-family:Arial,sans-serif;color:#263238">
                            <h2>Appointment confirmed</h2>
                            <p>Hello %s,</p>
                            <p>Your appointment has been successfully booked.</p>
                            <p><strong>Doctor:</strong> %s</p>
                            <p><strong>Appointment:</strong> %s</p>
                            <p>Please arrive a little before your scheduled time.</p>
                        </body>
                        </html>
                        """.formatted(
                        patientName,
                        doctorName,
                        appointmentDate
                );

                String text = """
                        Hello %s,

                        Your appointment has been successfully booked.

                        Doctor: %s
                        Appointment: %s

                        Please arrive a little before your scheduled time.
                        """.formatted(
                        patientName,
                        doctorName,
                        appointmentDate
                );

                yield new EmailMessage(recipient, subject, html, text);
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported email template: " + templateKey
            );
        };
    }

}