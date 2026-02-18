package com.acmebank.onboarding.infrastructure.web.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.domain.exception.EntityNotFoundException;
import com.acmebank.onboarding.infrastructure.web.ErrorResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class ApiExceptionHandlerTest {

  private ApiExceptionHandler handler;
  private WebRequest webRequest;

  @BeforeEach
  void setUp() {
    handler = new ApiExceptionHandler();
    MockHttpServletRequest servletRequest = new MockHttpServletRequest("POST", "/api/test");
    webRequest = new ServletWebRequest(servletRequest);
  }

  @AfterEach
  void tearDown() {
    MDC.clear();
  }

  @Nested
  @DisplayName("Constraint violation handling")
  class ConstraintViolationTests {

    @Test
    @DisplayName("returns 400 with empty field errors for empty violations")
    void handleConstraintViolation_emptyViolations_returns400() {
      Set<ConstraintViolation<?>> violations = Set.of();
      ConstraintViolationException ex =
          new ConstraintViolationException("Validation failed", violations);

      ResponseEntity<ErrorResponse> response = handler.handleConstraintViolation(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(400);
      assertThat(body.error()).isEqualTo("Validation Failed");
      assertThat(body.correlationId()).isNotNull();
      assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    @DisplayName("returns 400 with field details for actual violations")
    @SuppressWarnings("unchecked") // Mocking ConstraintViolation generics
    void handleConstraintViolation_withViolations_returns400WithFieldErrors() {
      Path mockPath = Mockito.mock(Path.class);
      Mockito.when(mockPath.toString()).thenReturn("email");

      ConstraintViolation<Object> violation = Mockito.mock(ConstraintViolation.class);
      Mockito.when(violation.getPropertyPath()).thenReturn(mockPath);
      Mockito.when(violation.getMessage()).thenReturn("must be a valid email");

      ConstraintViolationException ex =
          new ConstraintViolationException("Validation failed", Set.of(violation));

      ResponseEntity<ErrorResponse> response = handler.handleConstraintViolation(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.fieldErrors()).hasSize(1);
      assertThat(body.fieldErrors().get(0).field()).isEqualTo("email");
      assertThat(body.fieldErrors().get(0).message()).isEqualTo("must be a valid email");
    }
  }

  @Nested
  @DisplayName("MethodArgumentNotValid handling")
  class MethodArgumentNotValidTests {

    @Test
    @DisplayName("returns 400 with field details for @Valid body failures")
    void handleMethodArgumentNotValid_withFieldErrors_returns400WithFieldDetails() {
      BeanPropertyBindingResult bindingResult =
          new BeanPropertyBindingResult(new Object(), "request");
      bindingResult.addError(new FieldError("request", "name", "must not be blank"));
      bindingResult.addError(new FieldError("request", "email", "must be a valid email"));

      MethodArgumentNotValidException ex =
          new MethodArgumentNotValidException((MethodParameter) null, bindingResult);

      ResponseEntity<ErrorResponse> response = handler.handleMethodArgumentNotValid(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(400);
      assertThat(body.error()).isEqualTo("Validation Failed");
      assertThat(body.message()).isEqualTo("One or more fields failed validation");
      assertThat(body.fieldErrors()).hasSize(2);
      assertThat(body.fieldErrors())
          .extracting(ErrorResponse.FieldError::field)
          .containsExactlyInAnyOrder("name", "email");
      assertThat(body.fieldErrors())
          .extracting(ErrorResponse.FieldError::message)
          .containsExactlyInAnyOrder("must not be blank", "must be a valid email");
    }

    @Test
    @DisplayName("returns 400 with empty field errors when no field errors present")
    void handleMethodArgumentNotValid_noFieldErrors_returns400WithEmptyFieldErrors() {
      BeanPropertyBindingResult bindingResult =
          new BeanPropertyBindingResult(new Object(), "request");

      MethodArgumentNotValidException ex =
          new MethodArgumentNotValidException((MethodParameter) null, bindingResult);

      ResponseEntity<ErrorResponse> response = handler.handleMethodArgumentNotValid(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.fieldErrors()).isEmpty();
    }
  }

  @Nested
  @DisplayName("Type mismatch handling")
  class TypeMismatchTests {

    @Test
    @DisplayName("returns 400 for type mismatch with known required type")
    void handleTypeMismatch_integerExpected_returns400() {
      MethodArgumentTypeMismatchException ex =
          new MethodArgumentTypeMismatchException(
              "abc",
              Integer.class,
              "page",
              null,
              new NumberFormatException("For input string: abc"));

      ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(400);
      assertThat(body.error()).isEqualTo("Type Mismatch");
      assertThat(body.message()).contains("page");
      assertThat(body.message()).doesNotContain("abc");
      assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    @DisplayName("returns 400 for type mismatch with null required type")
    void handleTypeMismatch_nullRequiredType_returns400() {
      MethodArgumentTypeMismatchException ex =
          new MethodArgumentTypeMismatchException(
              "abc", null, "id", null, new IllegalArgumentException("bad"));

      ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.error()).isEqualTo("Type Mismatch");
      assertThat(body.message()).contains("id");
    }
  }

  @Nested
  @DisplayName("Generic exception handling")
  class GenericExceptionTests {

    @Test
    @DisplayName("returns 500 with generic message (no stack trace leak)")
    void handleGenericException_returns500WithSafeMessage() {
      Exception ex = new RuntimeException("Unexpected error");

      ResponseEntity<ErrorResponse> response = handler.handleGenericException(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(500);
      assertThat(body.error()).isEqualTo("Internal Server Error");
      // Message must NOT contain the raw exception detail
      assertThat(body.message()).doesNotContain("Unexpected error");
      assertThat(body.message()).contains("correlation ID");
      assertThat(body.correlationId()).isNotNull();
      assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    @DisplayName("reuses existing MDC correlation ID if present")
    void handleGenericException_withExistingMdcCorrelationId_reusesIt() {
      String existingId = "pre-existing-correlation-id";
      MDC.put("correlationId", existingId);

      Exception ex = new RuntimeException("test");

      ResponseEntity<ErrorResponse> response = handler.handleGenericException(ex, webRequest);

      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.correlationId()).isEqualTo(existingId);
    }
  }

  @Nested
  @DisplayName("Malformed request handling")
  class MalformedRequestTests {

    @Test
    @DisplayName("returns 400 for malformed JSON body")
    void handleHttpMessageNotReadable_returns400() {
      HttpMessageNotReadableException ex =
          new HttpMessageNotReadableException("Bad JSON", new MockHttpInputMessage(new byte[0]));

      ResponseEntity<ErrorResponse> response = handler.handleHttpMessageNotReadable(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(400);
      assertThat(body.error()).isEqualTo("Malformed Request");
      assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    @DisplayName("does not leak raw exception details in response")
    void handleHttpMessageNotReadable_doesNotLeakExceptionDetails() {
      String sensitiveDetail =
          "Unrecognized token 'password': expected JSON value at [Source:; line: 1]";
      HttpMessageNotReadableException ex =
          new HttpMessageNotReadableException(
              sensitiveDetail, new MockHttpInputMessage(new byte[0]));

      ResponseEntity<ErrorResponse> response = handler.handleHttpMessageNotReadable(ex, webRequest);

      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.message()).doesNotContain("password");
      assertThat(body.message()).doesNotContain("Unrecognized token");
      assertThat(body.message()).isEqualTo("Request body is missing or malformed");
    }
  }

  @Nested
  @DisplayName("Method not supported handling")
  class MethodNotSupportedTests {

    @Test
    @DisplayName("returns 405 for unsupported HTTP method")
    void handleMethodNotSupported_returns405() {
      HttpRequestMethodNotSupportedException ex =
          new HttpRequestMethodNotSupportedException("PATCH");

      ResponseEntity<ErrorResponse> response = handler.handleMethodNotSupported(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(405);
      assertThat(body.error()).isEqualTo("Method Not Allowed");
      assertThat(body.message()).contains("PATCH");
    }
  }

  @Nested
  @DisplayName("Missing parameter handling")
  class MissingParameterTests {

    @Test
    @DisplayName("returns 400 for missing required parameter")
    void handleMissingParameter_returns400() throws Exception {
      MissingServletRequestParameterException ex =
          new MissingServletRequestParameterException("page", "int");

      ResponseEntity<ErrorResponse> response = handler.handleMissingParameter(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(400);
      assertThat(body.error()).isEqualTo("Missing Parameter");
      assertThat(body.message()).contains("page");
    }
  }

  @Nested
  @DisplayName("Common response properties")
  class CommonResponseTests {

    @Test
    @DisplayName("all error responses include timestamp, path, and correlation ID")
    void allResponses_includeCommonFields() {
      Exception ex = new RuntimeException("test");

      ResponseEntity<ErrorResponse> response = handler.handleGenericException(ex, webRequest);

      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.timestamp()).isNotNull();
      assertThat(body.path()).isEqualTo("/api/test");
      assertThat(body.correlationId()).isNotNull().isNotBlank();
    }

    @Test
    @DisplayName("generates new correlation ID when MDC has none")
    void allResponses_generateCorrelationIdWhenMdcEmpty() {
      MDC.clear();
      Exception ex = new RuntimeException("test");

      ResponseEntity<ErrorResponse> response = handler.handleGenericException(ex, webRequest);

      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.correlationId())
          .isNotNull()
          .isNotBlank()
          .matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }
  }

  @Nested
  @DisplayName("Access denied handling")
  class AccessDeniedTests {

    @Test
    @DisplayName("returns 403 Forbidden for access denied")
    void handleAccessDenied_returns403() {
      var ex = new AccessDeniedException("Insufficient permissions");

      ResponseEntity<ErrorResponse> response = handler.handleAccessDenied(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(403);
      assertThat(body.error()).isEqualTo("Forbidden");
      assertThat(body.message()).doesNotContain("Insufficient permissions");
    }
  }

  @Nested
  @DisplayName("Authentication exception handling")
  class AuthenticationExceptionTests {

    @Test
    @DisplayName("returns 401 Unauthorized for authentication failure")
    void handleAuthenticationException_returns401() {
      var ex = new BadCredentialsException("Bad credentials");

      ResponseEntity<ErrorResponse> response =
          handler.handleAuthenticationException(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(401);
      assertThat(body.error()).isEqualTo("Unauthorized");
      assertThat(body.message()).doesNotContain("Bad credentials");
    }
  }

  @Nested
  @DisplayName("Not found handling (404)")
  class NotFoundTests {

    @Test
    @DisplayName("returns 404 for NoHandlerFoundException")
    void handleNotFound_noHandler_returns404() {
      var ex = new NoHandlerFoundException("GET", "/api/v1/nonexistent", null);

      ResponseEntity<ErrorResponse> response = handler.handleNotFound(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(404);
      assertThat(body.error()).isEqualTo("Not Found");
      assertThat(body.message()).isEqualTo("The requested resource was not found");
    }

    @Test
    @DisplayName("returns 404 for NoResourceFoundException")
    void handleNotFound_noResource_returns404() {
      var ex =
          new NoResourceFoundException(org.springframework.http.HttpMethod.GET, "missing.html");

      ResponseEntity<ErrorResponse> response = handler.handleNotFound(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(404);
      assertThat(body.error()).isEqualTo("Not Found");
    }
  }

  @Nested
  @DisplayName("EntityNotFoundException handling")
  class EntityNotFoundTests {

    @Test
    @DisplayName("returns 404 for entity not found")
    void handleEntityNotFound_returns404() {
      var ex = new EntityNotFoundException("Customer", "uuid-123");

      ResponseEntity<ErrorResponse> response = handler.handleEntityNotFound(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(404);
      assertThat(body.error()).isEqualTo("Not Found");
      assertThat(body.message()).contains("Customer");
      assertThat(body.message()).contains("uuid-123");
    }

    @Test
    @DisplayName("includes correlation ID in entity not found response")
    void handleEntityNotFound_includesCorrelationId() {
      MDC.put("correlationId", "test-corr-id");
      var ex = new EntityNotFoundException("Document", "doc-1");

      ResponseEntity<ErrorResponse> response = handler.handleEntityNotFound(ex, webRequest);

      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.correlationId()).isEqualTo("test-corr-id");
    }
  }

  @Nested
  @DisplayName("DomainException handling")
  class DomainExceptionTests {

    @Test
    @DisplayName("returns 400 with error code from domain exception")
    void handleDomainException_returns400WithErrorCode() {
      var ex = new EntityNotFoundException("Order", "ord-42");

      ResponseEntity<ErrorResponse> response = handler.handleDomainException(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(400);
      assertThat(body.error()).isEqualTo("ENTITY_NOT_FOUND");
      assertThat(body.message()).isEqualTo("Order not found: ord-42");
    }

    @Test
    @DisplayName("domain exception response includes common fields")
    void handleDomainException_includesCommonFields() {
      MDC.put("correlationId", "domain-corr-id");
      var ex = new EntityNotFoundException("Item", "item-1");

      ResponseEntity<ErrorResponse> response = handler.handleDomainException(ex, webRequest);

      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.timestamp()).isNotNull();
      assertThat(body.path()).isEqualTo("/api/test");
      assertThat(body.correlationId()).isEqualTo("domain-corr-id");
      assertThat(body.fieldErrors()).isEmpty();
    }
  }

  @Nested
  @DisplayName("IllegalArgumentException handling")
  class IllegalArgumentTests {

    @Test
    @DisplayName("returns 400 for illegal argument from record constructor validation")
    void handleIllegalArgument_returns400() {
      var ex = new IllegalArgumentException("confidence must be between 0.0 and 1.0, got 1.5");

      ResponseEntity<ErrorResponse> response = handler.handleIllegalArgument(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(400);
      assertThat(body.error()).isEqualTo("Invalid Argument");
      // Internal exception detail must NOT be exposed to the client (information-disclosure risk)
      assertThat(body.message())
          .isEqualTo("Request contains an invalid value")
          .doesNotContain("confidence");
    }

    @Test
    @DisplayName("includes correlation ID in illegal argument response")
    void handleIllegalArgument_includesCorrelationId() {
      MDC.put("correlationId", "iae-corr-id");
      var ex = new IllegalArgumentException("facesDetected must be non-negative");

      ResponseEntity<ErrorResponse> response = handler.handleIllegalArgument(ex, webRequest);

      ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.correlationId()).isEqualTo("iae-corr-id");
      assertThat(body.path()).isEqualTo("/api/test");
      assertThat(body.fieldErrors()).isEmpty();
    }
  }
}
