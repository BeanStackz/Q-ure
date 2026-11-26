package com.beanstack.qure.notification.provider;

import java.util.Map;
import java.util.Objects;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.beanstack.qure.notification.config.BrevoProperties;

@Component
@ConditionalOnProperty(
        name = "clinic.email.provider",
        havingValue = "brevo"
)
public class EmailProvider {

    private final BrevoProperties properties;
    private final RestClient restClient;

    public EmailProvider(BrevoProperties properties) {
        this.properties = properties;

        validateConfiguration();

        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .defaultHeader("api-key", properties.apiKey())
                .build();
    }

    public String send(EmailMessage message) {

        Map<String, Object> requestBody = Map.of(
                "sender", Map.of(
                        "email", properties.senderEmail(),
                        "name", properties.senderName()
                ),
                "to", new Object[]{
                        Map.of("email", message.recipient())
                },
                "subject", message.subject(),
                "htmlContent", message.htmlContent(),
                "textContent", message.textContent()
        );

        Map<?, ?> response = restClient.post()
                .uri("/v3/smtp/email")
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("messageId") == null) {
            throw new IllegalStateException(
                    "Brevo did not return a message ID"
            );
        }

        return Objects.toString(response.get("messageId"));
    }

    private void validateConfiguration() {

        if (isBlank(properties.apiKey())
                || isBlank(properties.senderEmail())
                || isBlank(properties.senderName())
                || isBlank(properties.baseUrl())) {

            throw new IllegalStateException(
                    "Brevo email configuration is incomplete"
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}