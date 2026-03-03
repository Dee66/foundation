package com.acmebank.onboarding.infrastructure.web.exception;

import com.acmebank.onboarding.domain.exception.DomainException;
import com.acmebank.onboarding.domain.exception.EntityNotFoundException;
import com.acmebank.onboarding.infrastructure.web.CorrelationIdFilter;
import com.acmebank.onboarding.infrastructure.web.ErrorResponse;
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
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Translates exceptions into standardized ErrorResponse payloads.
 *
 * <p>All responses include a correlation ID. Stack traces are never exposed to clients.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ErrorResponse> handleConstraintViolation(
      ConstraintViolationException ex, WebRequest request) {

    List<ErrorResponse.FieldError> fieldErrors =
        ex.getConstraintViolations().stream()
            .map(v -> new ErrorResponse.FieldError(v.getPropertyPath().toString(), v.getMessage()))
            .toList();

    log.warn("Constraint violation on {}: {}", extractPath(request), fieldErrors);
    return respond(
        HttpStatus.BAD_REQUEST,
        "Validation Failed",
        "One or more fields failed validation",
        request,
        fieldErrors);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex, WebRequest request) {

    List<ErrorResponse.FieldError> fieldErrors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> new ErrorResponse.FieldError(fe.getField(), fe.getDefaultMessage()))
            .toList();

    log.warn("Validation failed on {}: {}", extractPath(request), fieldErrors);
    return respond(
        HttpStatus.BAD_REQUEST,
        "Validation Failed",
        "One or more fields failed validation",
        request,
        fieldErrors);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex, WebRequest request) {

    log.warn("Malformed request body on {}: {}", extractPath(request), ex.getMessage());
    return respond(
        HttpStatus.BAD_REQUEST,
        "Malformed Request",
        "Request body is missing or malformed",
        request);
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleMethodNotSupported(
      HttpRequestMethodNotSupportedException ex, WebRequest request) {

    log.warn("Method not supported on {}: {}", extractPath(request), ex.getMethod());
    return respond(
        HttpStatus.METHOD_NOT_ALLOWED,
        "Method Not Allowed",
        "HTTP method " + ex.getMethod() + " is not supported for this endpoint",
        request);
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ErrorResponse> handleMissingParameter(
      MissingServletRequestParameterException ex, WebRequest request) {

    log.warn("Missing parameter on {}: {}", extractPath(request), ex.getParameterName());
    return respond(
        HttpStatus.BAD_REQUEST,
        "Missing Parameter",
        "Required parameter '" + ex.getParameterName() + "' is missing",
        request);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleTypeMismatch(
      MethodArgumentTypeMismatchException ex, WebRequest request) {

    Class<?> requiredType = ex.getRequiredType();
    String typeName = requiredType != null ? requiredType.getSimpleName() : "unknown";
    log.warn(
        "Type mismatch on {}: parameter '{}' expected type '{}'",
        extractPath(request),
        ex.getName(),
        typeName);
    return respond(
        HttpStatus.BAD_REQUEST,
        "Type Mismatch",
        "Parameter '" + ex.getName() + "' has invalid type",
        request);
  }

  @ExceptionHandler(EntityNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleEntityNotFound(
      EntityNotFoundException ex, WebRequest request) {

    log.warn("Entity not found on {}: {}", extractPath(request), ex.getMessage());
    return respond(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage(), request);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ErrorResponse> handleAccessDenied(
      AccessDeniedException ex, WebRequest request) {

    log.warn("Access denied on {}: {}", extractPath(request), ex.getMessage());
    return respond(
        HttpStatus.FORBIDDEN,
        "Forbidden",
        "You do not have permission to access this resource",
        request);
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<ErrorResponse> handleAuthenticationException(
      AuthenticationException ex, WebRequest request) {

    log.warn("Authentication failure on {}: {}", extractPath(request), ex.getMessage());
    return respond(
        HttpStatus.UNAUTHORIZED,
        "Unauthorized",
        "Authentication is required to access this resource",
        request);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleIllegalArgument(
      IllegalArgumentException ex, WebRequest request) {

    // Log the internal message (may contain implementation detail) but return a safe generic
    // string.
    log.warn("Illegal argument on {}: {}", extractPath(request), ex.getMessage());
    return respond(
        HttpStatus.BAD_REQUEST, "Invalid Argument", "Request contains an invalid value", request);
  }

  @ExceptionHandler(DomainException.class)
  public ResponseEntity<ErrorResponse> handleDomainException(
      DomainException ex, WebRequest request) {

    log.warn(
        "Domain exception on {}: code={}, message={}",
        extractPath(request),
        ex.getErrorCode(),
        ex.getMessage());
    return respond(HttpStatus.BAD_REQUEST, ex.getErrorCode(), ex.getMessage(), request);
  }

  @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
  public ResponseEntity<ErrorResponse> handleNotFound(Exception ex, WebRequest request) {

    log.warn("Resource not found on {}: {}", extractPath(request), ex.getMessage());
    return respond(
        HttpStatus.NOT_FOUND, "Not Found", "The requested resource was not found", request);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGenericException(Exception ex, WebRequest request) {

    log.error("Unhandled exception on {}: {}", extractPath(request), ex.getMessage(), ex);
    return respond(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "Internal Server Error",
        "An unexpected error occurred. Please contact support with correlation ID.",
        request);
  }

  /** Builds a standard error response without field-level details. */
  private ResponseEntity<ErrorResponse> respond(
      HttpStatus status, String error, String message, WebRequest request) {
    return respond(status, error, message, request, List.of());
  }

  /** Builds a standard error response with optional field-level details. */
  private ResponseEntity<ErrorResponse> respond(
      HttpStatus status,
      String error,
      String message,
      WebRequest request,
      List<ErrorResponse.FieldError> fieldErrors) {
    ErrorResponse body =
        new ErrorResponse(
            Instant.now(),
            status.value(),
            error,
            message,
            extractPath(request),
            resolveCorrelationId(),
            fieldErrors);
    return ResponseEntity.status(status).body(body);
  }

  private String extractPath(WebRequest request) {
    return request.getDescription(false).replace("uri=", "");
  }

  /**
   * Returns the correlation ID from MDC, or a fresh UUID if the MDC has not been set.
   *
   * <p>Does NOT write to MDC — MDC lifecycle is owned exclusively by {@link
   * com.acmebank.onboarding.infrastructure.web.CorrelationIdFilter}. Writing here would leave a
   * dangling MDC entry on async dispatch threads where the filter does not run.
   */
  private String resolveCorrelationId() {
    String correlationId = MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    return correlationId != null ? correlationId : UUID.randomUUID().toString();
  }
}
