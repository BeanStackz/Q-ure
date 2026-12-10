package com.beanstack.qure.ai.application;

import org.springframework.stereotype.Component;

@Component
public class AiModelFailureClassifier {

    public String classify(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            String exceptionName =
                    current.getClass().getSimpleName();

            switch (exceptionName) {

                case "RateLimitException":
                    return "MODEL_RATE_LIMIT_OR_QUOTA";

                case "InternalServerException":
                    return "MODEL_PROVIDER_UNAVAILABLE";

                case "OpenAIIoException":
                    return "MODEL_NETWORK_OR_TIMEOUT";

                case "UnauthorizedException":
                    return "MODEL_AUTHENTICATION_FAILED";

                case "PermissionDeniedException":
                    return "MODEL_PERMISSION_DENIED";

                case "BadRequestException":
                case "UnprocessableEntityException":
                    return "MODEL_INVALID_REQUEST";

                case "OpenAIInvalidDataException":
                    return "MODEL_INVALID_RESPONSE";

                default:
                    current = current.getCause();
            }
        }

        return "MODEL_CALL_FAILED";
    }
}