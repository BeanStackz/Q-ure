
package com.beanstack.qure.notification.application;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;

@Component
public class EmailFailureClassifier {

    public boolean isRetryable(Exception exception) {

        if (exception instanceof HttpStatusCodeException httpException) {

            int status = httpException.getStatusCode().value();

            return status == 408
                    || status == 429
                    || httpException.getStatusCode().is5xxServerError();
        }

        if (exception instanceof ResourceAccessException) {
            return true;
        }

        return false;
    }

    public String errorCode(Exception exception) {

        if (exception instanceof HttpStatusCodeException httpException) {
            return "HTTP_" + httpException.getStatusCode().value();
        }

        return exception.getClass().getSimpleName();
    }
}
