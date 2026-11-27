package com.hms.shared.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends HmsException {
    public ResourceNotFoundException(String errorCode, String fallbackMessage) {
        super(HttpStatus.NOT_FOUND, errorCode, "error.not_found", fallbackMessage);
    }
}
