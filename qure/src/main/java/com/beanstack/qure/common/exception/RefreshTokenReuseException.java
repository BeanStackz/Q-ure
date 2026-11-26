package com.beanstack.qure.common.exception;

public class RefreshTokenReuseException
        extends RuntimeException {

    public RefreshTokenReuseException() {
        super("Refresh token reuse detected. Session revoked.");
    }
}