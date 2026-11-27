package com.beanstack.qure.notification.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.beanstack.qure.identity.application.event.PasswordResetEmailEvent;
import com.beanstack.qure.identity.application.event.VerificationEmailEvent;
import com.beanstack.qure.notification.provider.EmailMessage;

@Component
public class IdentityEmailListener {

    private final EmailService emailService;
    private final EmailTemplateService templateService;

    public IdentityEmailListener(
            EmailService emailService,
            EmailTemplateService templateService
    ) {
        this.emailService = emailService;
        this.templateService = templateService;
    }

    @TransactionalEventListener
    public void sendVerificationEmail(VerificationEmailEvent event) {

        emailService.sendEmail(new EmailMessage(
                event.recipient(),
                "Verify your Patient Booking account",
                templateService.verificationEmail(event.verificationUrl()),
                "Verify your Patient Booking account using this link: "
                        + event.verificationUrl()
        ));
    }

    @TransactionalEventListener
    public void sendPasswordResetEmail(PasswordResetEmailEvent event) {

        emailService.sendEmail(new EmailMessage(
                event.recipient(),
                "Reset your Patient Booking password",
                templateService.passwordResetEmail(event.resetUrl()),
                "Reset your password using this link: "
                        + event.resetUrl()
        ));
    }
}