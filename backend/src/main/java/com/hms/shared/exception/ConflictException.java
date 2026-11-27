package com.hms.shared.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends HmsException {
    public ConflictException(String errorCode, String messageKey, String fallbackMessage, Object... args) {
        super(HttpStatus.CONFLICT, errorCode, messageKey, fallbackMessage, args);
    }
}
