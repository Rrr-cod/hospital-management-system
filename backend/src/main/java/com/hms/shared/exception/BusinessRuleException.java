package com.hms.shared.exception;

import org.springframework.http.HttpStatus;

public class BusinessRuleException extends HmsException {
    public BusinessRuleException(String errorCode, String messageKey, String fallbackMessage, Object... args) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, errorCode, messageKey, fallbackMessage, args);
    }
}
