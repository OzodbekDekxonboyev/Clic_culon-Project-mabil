package uz.atto.common.error;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import uz.atto.card.DuplicateCardException;
import uz.atto.auth.DuplicatePhoneException;
import uz.atto.auth.InvalidPasswordException;
import uz.atto.auth.InvalidPhoneException;
import uz.atto.auth.PasswordMismatchException;
import uz.atto.common.error.BusinessConflictException;
import uz.atto.common.error.BusinessRuleException;
import uz.atto.common.error.ResourceNotFoundException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        List<ApiErrorDetail> details = exception.getBindingResult().getFieldErrors().stream()
                .map(this::toDetail)
                .toList();
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Kiritilgan ma’lumotlarni tekshiring.", request, details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMalformedJson(HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "So‘rov formati noto‘g‘ri.", request, List.of());
    }

    @ExceptionHandler({MissingRequestHeaderException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ApiErrorResponse> handleInvalidRequest(HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "So‘rov ma’lumotlari noto‘g‘ri.", request, List.of());
    }

    @ExceptionHandler(DuplicatePhoneException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicatePhone(
            DuplicatePhoneException exception,
            HttpServletRequest request
    ) {
        return response(HttpStatus.CONFLICT, "PHONE_ALREADY_REGISTERED", exception.getMessage(), request, List.of());
    }

    @ExceptionHandler({InvalidPhoneException.class, InvalidPasswordException.class, PasswordMismatchException.class})
    public ResponseEntity<ApiErrorResponse> handleInvalidInput(RuntimeException exception, HttpServletRequest request) {
        String code = switch (exception) {
            case InvalidPhoneException ignored -> "INVALID_PHONE";
            case InvalidPasswordException ignored -> "INVALID_PASSWORD";
            default -> "PASSWORD_MISMATCH";
        };
        return response(HttpStatus.BAD_REQUEST, code, exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleBadCredentials(HttpServletRequest request) {
        return response(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Telefon yoki parol noto‘g‘ri.", request, List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, "RESOURCE_CONFLICT", "Ma’lumot mavjud qoidaga zid.", request, List.of());
    }

    @ExceptionHandler({BusinessConflictException.class, DuplicateCardException.class})
    public ResponseEntity<ApiErrorResponse> handleBusinessConflict(RuntimeException exception, HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, "RESOURCE_CONFLICT", exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException exception, HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessRule(BusinessRuleException exception, HttpServletRequest request) {
        return response(HttpStatus.UNPROCESSABLE_ENTITY, "BUSINESS_RULE_VIOLATION", exception.getMessage(), request, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(HttpServletRequest request) {
        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "Kutilmagan server xatosi yuz berdi.",
                request,
                List.of()
        );
    }

    private ApiErrorDetail toDetail(FieldError error) {
        return new ApiErrorDetail(error.getField(), error.getDefaultMessage());
    }

    private ResponseEntity<ApiErrorResponse> response(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            List<ApiErrorDetail> details
    ) {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                code,
                message,
                request.getRequestURI(),
                UUID.randomUUID().toString(),
                details
        );
        return ResponseEntity.status(status).body(body);
    }
}