package com.petcare.common.exception;

import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Domain/application exception carrying a structured {@link ErrorCode} and HTTP status.
 */
public class AppException extends RuntimeException {

    private final ErrorCode errorCode;
    private final HttpStatus status;
    private final List<String> details;

    public AppException(ErrorCode errorCode, String message) {
        this(errorCode, errorCode.getHttpStatus(), message, List.of());
    }

    public AppException(ErrorCode errorCode, String message, List<String> details) {
        this(errorCode, errorCode.getHttpStatus(), message, details);
    }

    public AppException(ErrorCode errorCode, HttpStatus status, String message) {
        this(errorCode, status, message, List.of());
    }

    public AppException(ErrorCode errorCode, HttpStatus status, String message, List<String> details) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
        this.details = details == null ? List.of() : List.copyOf(details);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public List<String> getDetails() {
        return details;
    }
}
