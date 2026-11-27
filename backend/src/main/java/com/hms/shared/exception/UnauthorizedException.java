package com.hms.shared.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends HmsException {
    public UnauthorizedException(String errorCode, String messageKey, String fallbackMessage, Object... args) {
        super(HttpStatus.UNAUTHORIZED, errorCode, messageKey, fallbackMessage, args);
    }
}
