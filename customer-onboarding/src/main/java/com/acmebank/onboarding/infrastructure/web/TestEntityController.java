package com.acmebank.onboarding.infrastructure.web;

import com.acmebank.onboarding.api.ApiVersion;
import com.acmebank.onboarding.application.service.TestEntityService;
import com.acmebank.onboarding.domain.model.TestEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for the TestEntity vertical slice.
 *
 * <p>Proves the full request pipeline: filter chain → API versioning →
 * validation → service → repository → exception handler → response.
 *
 */
@RestController
@ApiVersion(1)
@RequestMapping("/test-entities")
@Tag(name = "Test Entities", description = "Infrastructure test endpoints (DELETE ON DAY 1)")
public class TestEntityController {

  private final TestEntityService service;

  public TestEntityController(TestEntityService service) {
    this.service = service;
  }

  @GetMapping
  @Operation(summary = "List all test entities", description = "Returns all test entities. For infrastructure validation only.")
  @ApiResponse(responseCode = "200", description = "List of test entities")
  public List<TestEntityResponse> list() {
    return service.findAll().stream()
        .map(TestEntityResponse::from)
        .toList();
  }

  @GetMapping("/{id}")
  @Operation(summary = "Get test entity by ID", description = "Returns a single test entity by UUID.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Test entity found"),
      @ApiResponse(responseCode = "404", description = "Test entity not found", content = @Content)
  })
  public ResponseEntity<TestEntityResponse> findById(
      @Parameter(description = "Test entity UUID", required = true) @PathVariable UUID id) {
    return service.findById(id)
        .map(TestEntityResponse::from)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(summary = "Create test entity", description = "Creates a new test entity with the given name.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Test entity created"),
      @ApiResponse(responseCode = "400", description = "Validation error", content = @Content)
  })
  public TestEntityResponse create(@Valid @RequestBody CreateTestEntityRequest request) {
    TestEntity entity = service.create(request.name());
    return TestEntityResponse.from(entity);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "Delete test entity", description = "Deletes a test entity by UUID.")
  @ApiResponse(responseCode = "204", description = "Test entity deleted")
  public void delete(
      @Parameter(description = "Test entity UUID", required = true) @PathVariable UUID id) {
    service.delete(id);
  }

  /** Request body for creating a test entity. */
  @Schema(description = "Request to create a test entity")
  public record CreateTestEntityRequest(
      @Schema(description = "Entity name", example = "Test Entity 1", maxLength = 255)
      @NotBlank @Size(max = 255) String name) {}

  /** Response DTO for test entity. */
  @Schema(description = "Test entity response")
  public record TestEntityResponse(
      @Schema(description = "Entity UUID") UUID id,
      @Schema(description = "Entity name") String name,
      @Schema(description = "Creation timestamp") Instant createdAt) {

    static TestEntityResponse from(TestEntity entity) {
      return new TestEntityResponse(
          entity.getId(),
          entity.getName(),
          entity.getCreatedAt());
    }
  }
}
