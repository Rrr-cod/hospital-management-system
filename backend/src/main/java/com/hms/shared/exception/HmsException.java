package com.hms.shared.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public abstract class HmsException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;
    private final String messageKey;
    private final transient Object[] args;

    protected HmsException(HttpStatus status, String errorCode, String messageKey, String fallbackMessage, Object... args) {
        super(fallbackMessage);
        this.status = status;
        this.errorCode = errorCode;
        this.messageKey = messageKey;
        this.args = args;
    }
}
