
package com.beanstack.qure.ai.context;

import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class ConsultationContextFingerprint {

    private final ObjectMapper objectMapper;

    public ConsultationContextFingerprint(
            ObjectMapper objectMapper
    ) {
        this.objectMapper = objectMapper;
    }

    public String calculate(ConsultationAiContext context) {

        try {
            byte[] serializedContext =
                    objectMapper.writeValueAsBytes(context);

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(serializedContext);

            return HexFormat.of().formatHex(hash);

        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Unable to serialize consultation context",
                    exception
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    exception
            );
        }
    }
}
