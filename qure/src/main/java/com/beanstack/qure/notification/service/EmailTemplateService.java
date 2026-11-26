package com.beanstack.qure.notification.service;

import org.springframework.stereotype.Service;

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
}