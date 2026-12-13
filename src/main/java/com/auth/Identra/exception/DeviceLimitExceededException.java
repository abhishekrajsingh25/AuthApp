package com.auth.Identra.exception;

public class DeviceLimitExceededException extends RuntimeException {

    public DeviceLimitExceededException(String message) {
        super(message);
    }
}