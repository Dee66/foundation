package com.acmebank.onboarding.infrastructure.web.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.domain.exception.DatabaseException;
import com.acmebank.onboarding.domain.exception.DuplicateEntityException;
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleConstraintViolation(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleConstraintViolation(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleMethodArgumentNotValid(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(400);
      assertThat(body.error()).isEqualTo("Validation Failed");
      assertThat(body.message()).isEqualTo("One or more fields failed validation");
      assertThat(body.fieldErrors()).hasSize(2);
      assertThat(body.fieldErrors())
          .extracting(ApiExceptionHandler.FieldError::field)
          .containsExactlyInAnyOrder("name", "email");
      assertThat(body.fieldErrors())
          .extracting(ApiExceptionHandler.FieldError::message)
          .containsExactlyInAnyOrder("must not be blank", "must be a valid email");
    }

    @Test
    @DisplayName("returns 400 with empty field errors when no field errors present")
    void handleMethodArgumentNotValid_noFieldErrors_returns400WithEmptyFieldErrors() {
      BeanPropertyBindingResult bindingResult =
          new BeanPropertyBindingResult(new Object(), "request");

      MethodArgumentNotValidException ex =
          new MethodArgumentNotValidException((MethodParameter) null, bindingResult);

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleMethodArgumentNotValid(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleTypeMismatch(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleTypeMismatch(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleGenericException(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleGenericException(ex, webRequest);

      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleHttpMessageNotReadable(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleHttpMessageNotReadable(ex, webRequest);

      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleMethodNotSupported(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleMissingParameter(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleGenericException(ex, webRequest);

      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.timestamp()).isNotNull();
      assertThat(body.path()).isEqualTo("/api/test");
      assertThat(body.correlationId()).isNotNull().isNotBlank();
    }

    @Test
    @DisplayName("generates new correlation ID when MDC has none")
    void allResponses_generateCorrelationIdWhenMdcEmpty() {
      MDC.clear();
      Exception ex = new RuntimeException("test");

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleGenericException(ex, webRequest);

      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.correlationId())
          .isNotNull()
          .isNotBlank()
          .matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }
  }

  @Nested
  @DisplayName("Duplicate entity handling")
  class DuplicateEntityTests {

    @Test
    @DisplayName("returns 409 Conflict for duplicate entity")
    void handleDuplicateEntity_returns409() {
      var ex = new DuplicateEntityException("User", "user@example.com");

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleDuplicateEntity(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(409);
      assertThat(body.error()).isEqualTo("Conflict");
      assertThat(body.correlationId()).isNotNull();
      assertThat(body.fieldErrors()).isEmpty();
    }
  }

  @Nested
  @DisplayName("Database exception handling")
  class DatabaseExceptionTests {

    @Test
    @DisplayName("returns 503 for transient database failure")
    void handleDatabaseException_transient_returns503() {
      var ex = new DatabaseException("Connection refused", new RuntimeException(), true);

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleDatabaseException(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(503);
      assertThat(body.message()).contains("retry");
    }

    @Test
    @DisplayName("returns 500 for non-transient database failure")
    void handleDatabaseException_nonTransient_returns500() {
      var ex = new DatabaseException("Constraint violation", new RuntimeException());

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleDatabaseException(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(500);
      assertThat(body.message()).contains("correlation ID");
    }
  }

  @Nested
  @DisplayName("Access denied handling")
  class AccessDeniedTests {

    @Test
    @DisplayName("returns 403 Forbidden for access denied")
    void handleAccessDenied_returns403() {
      var ex = new AccessDeniedException("Insufficient permissions");

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleAccessDenied(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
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

      ResponseEntity<ApiExceptionHandler.ErrorResponse> response =
          handler.handleAuthenticationException(ex, webRequest);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
      ApiExceptionHandler.ErrorResponse body = Objects.requireNonNull(response.getBody());
      assertThat(body.status()).isEqualTo(401);
      assertThat(body.error()).isEqualTo("Unauthorized");
      assertThat(body.message()).doesNotContain("Bad credentials");
    }
  }
}
