package com.petcare.common.exception;

import com.petcare.common.api.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Translates application, validation, security, and unexpected exceptions into {@link ApiResponse} envelopes.
 */
@RestControllerAdvice
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Void>> handleAppException(AppException ex) {
        if (ex.getStatus().is5xxServerError()) {
            log.error("Application error [{}]: {}", ex.getErrorCode().getCode(), ex.getMessage(), ex);
        } else {
            log.warn("Application error [{}]: {}", ex.getErrorCode().getCode(), ex.getMessage());
        }
        return buildErrorResponse(ex.getErrorCode(), ex.getStatus(), ex.getMessage(), ex.getDetails());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .toList();
        return buildErrorResponse(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        List<String> details = ex.getConstraintViolations().stream()
                .map(v -> {
                    String message = v.getMessage() != null && !v.getMessage().isBlank()
                            ? v.getMessage()
                            : "giá trị không hợp lệ";
                    return v.getPropertyPath() + ": " + message;
                })
                .toList();
        return buildErrorResponse(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", details);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ApiResponse<Void>> handlePropertyReference(PropertyReferenceException ex) {
        return buildErrorResponse(
                ErrorCode.VALIDATION_ERROR,
                HttpStatus.BAD_REQUEST,
                "Trường sắp xếp không hợp lệ",
                List.of(ex.getPropertyName() + ": trường sắp xếp không được hỗ trợ")
        );
    }

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MissingServletRequestParameterException.class,
        MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleMalformedRequest(Exception ex) {
        return buildErrorResponse(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Dữ liệu gửi lên không đúng định dạng", List.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthenticationException(AuthenticationException ex) {
        return buildErrorResponse(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập", List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(AccessDeniedException ex) {
        return buildErrorResponse(ErrorCode.FORBIDDEN, HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này", List.of());
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleNotFound(Exception ex) {
        return buildErrorResponse(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "Không tìm thấy tài nguyên yêu cầu", List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception ex) {
        log.error("Unhandled exception", ex);
        return buildErrorResponse(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống, vui lòng thử lại sau", List.of());
    }

    private ResponseEntity<ApiResponse<Void>> buildErrorResponse(
            ErrorCode errorCode,
            HttpStatus status,
            String message,
            List<String> details
    ) {
        return ResponseEntity.status(status).body(ApiResponse.error(errorCode, message, details));
    }

    private String formatFieldError(FieldError error) {
        String defaultMessage = error.getDefaultMessage() != null ? error.getDefaultMessage() : "giá trị không hợp lệ";
        return error.getField() + ": " + defaultMessage;
    }
}
