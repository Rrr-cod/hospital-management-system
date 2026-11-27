package com.hms.shared.exception;

import com.hms.shared.context.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final MessageSource messageSource;

    public record FieldValidationError(String field, String message) {
    }

    @ExceptionHandler(HmsException.class)
    public ProblemDetail handleHmsException(HmsException ex, HttpServletRequest request) {
        Locale locale = LocaleContextHolder.getLocale();
        String localized = messageSource.getMessage(ex.getMessageKey(), ex.getArgs(), ex.getMessage(), locale);

        ProblemDetail pd = ProblemDetail.forStatusAndDetail(ex.getStatus(), localized);
        pd.setTitle(ex.getStatus().getReasonPhrase());
        pd.setType(URI.create("https://api.hms.in/errors/" + ex.getErrorCode().toLowerCase(Locale.ROOT)));
        pd.setInstance(URI.create(request.getRequestURI()));
        enrichMetadata(pd, ex.getErrorCode());
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Locale locale = LocaleContextHolder.getLocale();
        String detail = messageSource.getMessage("error.validation", null, "One or more request fields are invalid.", locale);
        List<FieldValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();

        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        pd.setTitle("Validation Failed");
        pd.setType(URI.create("https://api.hms.in/errors/validation-failed"));
        pd.setInstance(URI.create(request.getRequestURI()));
        pd.setProperty("fieldErrors", errors);
        enrichMetadata(pd, "VALIDATION_ERROR");
        return pd;
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(OptimisticLockingFailureException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "The record was modified concurrently. Please refresh and retry.");
        pd.setTitle("Conflict");
        pd.setType(URI.create("https://api.hms.in/errors/stale-resource-version"));
        pd.setInstance(URI.create(request.getRequestURI()));
        enrichMetadata(pd, "STALE_RESOURCE_VERSION");
        return pd;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action.");
        pd.setTitle("Forbidden");
        pd.setType(URI.create("https://api.hms.in/errors/forbidden"));
        pd.setInstance(URI.create(request.getRequestURI()));
        enrichMetadata(pd, "ACCESS_DENIED");
        return pd;
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Authentication is required or has expired.");
        pd.setTitle("Unauthorized");
        pd.setType(URI.create("https://api.hms.in/errors/unauthorized"));
        pd.setInstance(URI.create(request.getRequestURI()));
        enrichMetadata(pd, "UNAUTHORIZED");
        return pd;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
        String correlationId = TenantContext.getCorrelationId();
        log.error("Unhandled exception [correlationId={}] on {} {}", correlationId, request.getMethod(), request.getRequestURI(), ex);

        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please contact support with the correlation ID.");
        pd.setTitle("Internal Server Error");
        pd.setType(URI.create("https://api.hms.in/errors/internal-error"));
        pd.setInstance(URI.create(request.getRequestURI()));
        enrichMetadata(pd, "INTERNAL_ERROR");
        return pd;
    }

    private FieldValidationError toFieldError(FieldError err) {
        return new FieldValidationError(err.getField(), err.getDefaultMessage());
    }

    private void enrichMetadata(ProblemDetail pd, String errorCode) {
        pd.setProperty("errorCode", errorCode);
        pd.setProperty("correlationId", TenantContext.getCorrelationId());
        pd.setProperty("timestamp", Instant.now().toString());
    }
}
