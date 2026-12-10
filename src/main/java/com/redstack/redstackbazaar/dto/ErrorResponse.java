package com.redstack.redstackbazaar.dto;

import java.time.LocalDateTime;

public class ErrorResponse {
    public LocalDateTime timestamp = LocalDateTime.now();
    public int status;
    public String message;
    public String path;
    public ErrorResponse(int status, String message, String path) {
        this.status = status;
        this.message = message;
        this.path = path;
    }
}

