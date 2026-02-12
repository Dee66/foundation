package com.acmebank.onboarding.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acmebank.onboarding.application.service.TestEntityService;
import com.acmebank.onboarding.domain.model.TestEntity;
import com.acmebank.onboarding.infrastructure.web.exception.ApiExceptionHandler;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Unit tests for {@link TestEntityController}.
 *
 * <p>Uses standalone MockMvc — no Spring context needed.
 * Wires the exception handler to verify consistent ErrorResponse format.
 *
 */
@DisplayName("TestEntityController")
class TestEntityControllerTest {

  private MockMvc mockMvc;
  private TestEntityService service;

  @BeforeEach
  void setUp() {
    service = mock(TestEntityService.class);
    TestEntityController controller = new TestEntityController(service);
    mockMvc = MockMvcBuilders.standaloneSetup(controller)
        .setControllerAdvice(new ApiExceptionHandler())
        .build();
  }

  @Nested
  @DisplayName("GET /test-entities")
  class ListTests {

    @Test
    void list_returnsEntities() throws Exception {
      when(service.findAll()).thenReturn(
          List.of(new TestEntity("alpha"), new TestEntity("bravo")));

      mockMvc.perform(get("/test-entities"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.length()").value(2))
          .andExpect(jsonPath("$[0].name").value("alpha"))
          .andExpect(jsonPath("$[1].name").value("bravo"));
    }

    @Test
    void list_empty_returnsEmptyArray() throws Exception {
      when(service.findAll()).thenReturn(List.of());

      mockMvc.perform(get("/test-entities"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.length()").value(0));
    }
  }

  @Nested
  @DisplayName("GET /test-entities/{id}")
  class FindByIdTests {

    @Test
    void findById_existing_returns200() throws Exception {
      when(service.findById(any(UUID.class)))
          .thenReturn(Optional.of(new TestEntity("found")));

      mockMvc.perform(get("/test-entities/{id}", UUID.randomUUID()))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.name").value("found"));
    }

    @Test
    void findById_nonExistent_returns404() throws Exception {
      when(service.findById(any(UUID.class))).thenReturn(Optional.empty());

      mockMvc.perform(get("/test-entities/{id}", UUID.randomUUID()))
          .andExpect(status().isNotFound());
    }
  }

  @Nested
  @DisplayName("POST /test-entities")
  class CreateTests {

    @Test
    void create_validRequest_returns201() throws Exception {
      TestEntity entity = new TestEntity("new entity");
      when(service.create(any(String.class))).thenReturn(entity);

      mockMvc.perform(post("/test-entities")
              .contentType(MediaType.APPLICATION_JSON)
              .content("{\"name\": \"new entity\"}"))
          .andExpect(status().isCreated())
          .andExpect(jsonPath("$.name").value("new entity"));
    }

    @Test
    void create_blankName_returns400WithFieldErrors() throws Exception {
      mockMvc.perform(post("/test-entities")
              .contentType(MediaType.APPLICATION_JSON)
              .content("{\"name\": \"\"}"))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.error").value("Validation Failed"))
          .andExpect(jsonPath("$.fieldErrors").isNotEmpty());
    }

    @Test
    void create_missingBody_returns400() throws Exception {
      mockMvc.perform(post("/test-entities")
              .contentType(MediaType.APPLICATION_JSON))
          .andExpect(status().isBadRequest());
    }
  }

  @Nested
  @DisplayName("DELETE /test-entities/{id}")
  class DeleteTests {

    @Test
    void delete_returns204() throws Exception {
      UUID id = UUID.randomUUID();

      mockMvc.perform(delete("/test-entities/{id}", id))
          .andExpect(status().isNoContent());

      verify(service).delete(id);
    }
  }
}
