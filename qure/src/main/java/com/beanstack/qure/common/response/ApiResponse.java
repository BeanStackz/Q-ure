package com.beanstack.qure.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

public record ApiResponse<T>(
        boolean success,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String code,
        String message,
        T data,
        Instant timestamp
) {

    public static <T> ApiResponse<T> success(
            String message,
            T data
    ) {
        return new ApiResponse<>(
                true,
                null,
                message,
                data,
                Instant.now()
        );
    }

    public static <T> ApiResponse<T> error(
            String message
    ) {
        return error(null, message);
    }

    public static <T> ApiResponse<T> error(
            String code,
            String message
    ) {
        return new ApiResponse<>(
                false,
                code,
                message,
                null,
                Instant.now()
        );
    }
}