package com.acmebank.onboarding.infrastructure.web.exception;

import com.acmebank.onboarding.domain.exception.BusinessRuleViolationException;
import com.acmebank.onboarding.domain.exception.DatabaseException;
import com.acmebank.onboarding.domain.exception.DomainException;
import com.acmebank.onboarding.domain.exception.DuplicateEntityException;
import com.acmebank.onboarding.domain.exception.EntityNotFoundException;
import com.acmebank.onboarding.domain.exception.IntegrationException;
import com.acmebank.onboarding.domain.exception.StorageNotFoundException;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Translates exceptions into standardized ErrorResponse payloads.
 *
 * <p>All responses include a correlation ID. Stack traces are never exposed to clients. May evolve
 * after ADR-002 (Error Handling) is decided.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
  private static final String CORRELATION_ID_KEY = "correlationId";

  /** Handles Jakarta Bean Validation constraint violations. */
  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ErrorResponse> handleConstraintViolation(
      ConstraintViolationException ex, WebRequest request) {

    List<FieldError> fieldErrors =
        ex.getConstraintViolations().stream()
            .map(v -> new FieldError(v.getPropertyPath().toString(), v.getMessage()))
            .toList();

    log.warn("Constraint violation on {}: {}", extractPath(request), fieldErrors);

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.BAD_REQUEST.value(),
            "Validation Failed",
            "One or more fields failed validation",
            extractPath(request),
            resolveCorrelationId(),
            fieldErrors);

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  /** Handles @Valid request body validation failures. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex, WebRequest request) {

    List<FieldError> fieldErrors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> new FieldError(fe.getField(), fe.getDefaultMessage()))
            .toList();

    log.warn("Validation failed on {}: {}", extractPath(request), fieldErrors);

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.BAD_REQUEST.value(),
            "Validation Failed",
            "One or more fields failed validation",
            extractPath(request),
            resolveCorrelationId(),
            fieldErrors);

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  /** Handles malformed JSON request bodies. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex, WebRequest request) {

    log.warn("Malformed request body on {}: {}", extractPath(request), ex.getMessage());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.BAD_REQUEST.value(),
            "Malformed Request",
            "Request body is missing or malformed",
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  /** Handles unsupported HTTP methods (405). */
  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleMethodNotSupported(
      HttpRequestMethodNotSupportedException ex, WebRequest request) {

    log.warn("Method not supported on {}: {}", extractPath(request), ex.getMethod());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.METHOD_NOT_ALLOWED.value(),
            "Method Not Allowed",
            "HTTP method " + ex.getMethod() + " is not supported for this endpoint",
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(error);
  }

  /** Handles missing required request parameters. */
  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ErrorResponse> handleMissingParameter(
      MissingServletRequestParameterException ex, WebRequest request) {

    log.warn("Missing parameter on {}: {}", extractPath(request), ex.getParameterName());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.BAD_REQUEST.value(),
            "Missing Parameter",
            "Required parameter '" + ex.getParameterName() + "' is missing",
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  /** Handles type mismatch on request parameters. */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleTypeMismatch(
      MethodArgumentTypeMismatchException ex, WebRequest request) {

    log.warn(
        "Type mismatch on {}: parameter '{}' expected type '{}'",
        extractPath(request),
        ex.getName(),
        ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown");

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.BAD_REQUEST.value(),
            "Type Mismatch",
            "Parameter '" + ex.getName() + "' has invalid type",
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  /** Handles entity not found (domain exception). */
  @ExceptionHandler(EntityNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleEntityNotFound(
      EntityNotFoundException ex, WebRequest request) {

    log.warn("Entity not found on {}: {}", extractPath(request), ex.getMessage());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.NOT_FOUND.value(),
            "Not Found",
            ex.getMessage(),
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  /** Handles storage not found (document missing). */
  @ExceptionHandler(StorageNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleStorageNotFound(
      StorageNotFoundException ex, WebRequest request) {

    log.warn("Storage not found on {}: {}", extractPath(request), ex.getMessage());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.NOT_FOUND.value(),
            "Document Not Found",
            ex.getMessage(),
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  /** Handles business rule violations. */
  @ExceptionHandler(BusinessRuleViolationException.class)
  public ResponseEntity<ErrorResponse> handleBusinessRuleViolation(
      BusinessRuleViolationException ex, WebRequest request) {

    log.warn(
        "Business rule violation on {}: rule={}, message={}",
        extractPath(request),
        ex.getRuleName(),
        ex.getMessage());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.UNPROCESSABLE_ENTITY.value(),
            "Business Rule Violation",
            ex.getMessage(),
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(error);
  }

  /** Handles integration failures (external service errors). */
  @ExceptionHandler(IntegrationException.class)
  public ResponseEntity<ErrorResponse> handleIntegrationException(
      IntegrationException ex, WebRequest request) {

    log.error(
        "Integration failure on {}: service={}, retryable={}, message={}",
        extractPath(request),
        ex.getServiceName(),
        ex.isRetryable(),
        ex.getMessage());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.SERVICE_UNAVAILABLE.value(),
            "Service Unavailable",
            "External service temporarily unavailable. Please try again later.",
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
  }

  /** Handles duplicate entity (uniqueness constraint violation). */
  @ExceptionHandler(DuplicateEntityException.class)
  public ResponseEntity<ErrorResponse> handleDuplicateEntity(
      DuplicateEntityException ex, WebRequest request) {

    log.warn(
        "Duplicate entity on {}: type={}, identifier={}",
        extractPath(request),
        ex.getEntityType(),
        ex.getIdentifier());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.CONFLICT.value(),
            "Conflict",
            ex.getMessage(),
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
  }

  /** Handles database failures (persistence errors). */
  @ExceptionHandler(DatabaseException.class)
  public ResponseEntity<ErrorResponse> handleDatabaseException(
      DatabaseException ex, WebRequest request) {

    log.error(
        "Database failure on {}: transient={}, message={}",
        extractPath(request),
        ex.isTransientFailure(),
        ex.getMessage());

    HttpStatus status =
        ex.isTransientFailure() ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.INTERNAL_SERVER_ERROR;
    String detail =
        ex.isTransientFailure()
            ? "A transient database error occurred. Please retry."
            : "A database error occurred. Please contact support with correlation ID.";

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            status.value(),
            status.getReasonPhrase(),
            detail,
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(status).body(error);
  }

  /** Handles Spring Security access denied (authenticated but not authorized). */
  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ErrorResponse> handleAccessDenied(
      AccessDeniedException ex, WebRequest request) {

    log.warn("Access denied on {}: {}", extractPath(request), ex.getMessage());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.FORBIDDEN.value(),
            "Forbidden",
            "You do not have permission to access this resource",
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
  }

  /** Handles authentication failures (missing or invalid credentials). */
  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<ErrorResponse> handleAuthenticationException(
      AuthenticationException ex, WebRequest request) {

    log.warn("Authentication failure on {}: {}", extractPath(request), ex.getMessage());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.UNAUTHORIZED.value(),
            "Unauthorized",
            "Authentication is required to access this resource",
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
  }

  /** Handles any other domain exception not specifically caught above. */
  @ExceptionHandler(DomainException.class)
  public ResponseEntity<ErrorResponse> handleDomainException(
      DomainException ex, WebRequest request) {

    log.warn(
        "Domain exception on {}: code={}, message={}",
        extractPath(request),
        ex.getErrorCode(),
        ex.getMessage());

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.BAD_REQUEST.value(),
            ex.getErrorCode(),
            ex.getMessage(),
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  /** Catch-all for unexpected exceptions. Logs stack trace, returns generic message. */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGenericException(Exception ex, WebRequest request) {

    log.error("Unhandled exception on {}: {}", extractPath(request), ex.getMessage(), ex);

    ErrorResponse error =
        new ErrorResponse(
            Instant.now().toString(),
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            "Internal Server Error",
            "An unexpected error occurred. Please contact support with correlation ID.",
            extractPath(request),
            resolveCorrelationId(),
            List.of());

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
  }

  private String extractPath(WebRequest request) {
    return request.getDescription(false).replace("uri=", "");
  }

  private String resolveCorrelationId() {
    String correlationId = MDC.get(CORRELATION_ID_KEY);
    if (correlationId == null) {
      correlationId = UUID.randomUUID().toString();
      MDC.put(CORRELATION_ID_KEY, correlationId);
    }
    return correlationId;
  }

  /** Standardized API error response. */
  public record ErrorResponse(
      String timestamp,
      int status,
      String error,
      String message,
      String path,
      String correlationId,
      List<FieldError> fieldErrors) {}

  public record FieldError(String field, String message) {}
}
