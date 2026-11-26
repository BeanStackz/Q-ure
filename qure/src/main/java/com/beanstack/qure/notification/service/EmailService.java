package com.beanstack.qure.notification.service;

import org.springframework.stereotype.Service;

import com.beanstack.qure.notification.provider.EmailMessage;
import com.beanstack.qure.notification.provider.EmailProvider;

@Service
public class EmailService {

    private final EmailProvider emailProvider;

    public EmailService(EmailProvider emailProvider) {
        this.emailProvider = emailProvider;
    }

    public String sendEmail(EmailMessage message) {
        return emailProvider.send(message);
    }
}