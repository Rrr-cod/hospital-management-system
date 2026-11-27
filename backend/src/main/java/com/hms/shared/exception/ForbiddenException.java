package com.hms.shared.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends HmsException {
    public ForbiddenException(String errorCode, String fallbackMessage) {
        super(HttpStatus.FORBIDDEN, errorCode, "error.forbidden", fallbackMessage);
    }
}
