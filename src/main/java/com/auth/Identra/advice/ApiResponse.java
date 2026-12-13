package com.auth.Identra.advice;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ApiResponse<T> {

    private boolean success;
    private LocalDateTime timeStamp;
    private T data;
    private ApiError apiError;

    public ApiResponse() {
        this.timeStamp = LocalDateTime.now();
    }

    public ApiResponse(T data) {
        this();
        this.success = true;
        this.data = data;
    }

    public ApiResponse(ApiError error) {
        this();
        this.success = false;
        this.apiError = error;
    }
}
