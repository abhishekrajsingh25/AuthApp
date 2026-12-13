package com.auth.Identra.exception;

import lombok.Getter;

import java.util.UUID;

@Getter
public class EmailNotVerifiedException extends RuntimeException {

    private final UUID userId;

    public EmailNotVerifiedException(UUID userId, String message) {
        super(message);
        this.userId = userId;
    }
}