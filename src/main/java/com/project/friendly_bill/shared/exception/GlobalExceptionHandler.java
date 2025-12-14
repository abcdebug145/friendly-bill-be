package com.project.friendly_bill.shared.exception;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.project.friendly_bill.shared.common.api.ApiResponse;

import lombok.RequiredArgsConstructor;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {
    private final MessageSource messageSource;

    @ExceptionHandler(FBException.class)
    public ResponseEntity<ApiResponse<?>> handleFBException(FBException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        String localizedMessage = messageSource.getMessage(
                "error." + errorCode.name(),
                null,
                errorCode.getMessage(),
                LocaleContextHolder.getLocale());

        ApiResponse<?> response = ApiResponse.builder()
                .success(false)
                .code(errorCode.getCode())
                .message(localizedMessage)
                .build();

        return ResponseEntity.status(httpStatusFor(errorCode)).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidationException(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage() == null ? "Invalid request" : error.getDefaultMessage())
                .orElse("Invalid request");

        return ResponseEntity.badRequest().body(ApiResponse.builder()
                .success(false)
                .code(ErrorCode.BAD_REQUEST.getCode())
                .message(message)
                .build());
    }

    @ExceptionHandler({ ConstraintViolationException.class, MethodArgumentTypeMismatchException.class })
    public ResponseEntity<ApiResponse<?>> handleBadRequest(Exception ex) {
        return ResponseEntity.badRequest().body(ApiResponse.builder()
                .success(false)
                .code(ErrorCode.BAD_REQUEST.getCode())
                .message("Invalid request")
                .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleUnexpectedException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.builder()
                .success(false)
                .code(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode())
                .message(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage())
                .build());
    }

    private static HttpStatus httpStatusFor(ErrorCode code) {
        return switch (code) {
            case INVALID_CREDENTIALS, UNAUTHORIZED, BAD_CREDENTIALS, TOKEN_EXPIRED, INVALID_TOKEN -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN, UNAUTHORIZED_ACCESS -> HttpStatus.FORBIDDEN;
            case USER_NOT_FOUND, GROUP_NOT_FOUND, EXPENSE_NOT_FOUND, MEMBER_NOT_FOUND, SETTLEMENT_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case BAD_REQUEST, WEAK_PASSWORD, INVALID_PROVIDER -> HttpStatus.BAD_REQUEST;
            case EMAIL_ALREADY_IN_USE, ALREADY_A_MEMBER, MEMBER_REQUEST_ALREADY_EXISTS -> HttpStatus.CONFLICT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
