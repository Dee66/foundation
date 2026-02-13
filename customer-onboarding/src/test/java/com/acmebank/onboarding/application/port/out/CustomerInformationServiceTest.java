package com.acmebank.onboarding.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("CustomerInformationService")
class CustomerInformationServiceTest {

  @Nested
  @DisplayName("Lambda implementation")
  class LambdaImplementationTest {

    private final CustomerInformationService service =
        new CustomerInformationService() {
          @Override
          public Optional<CustomerReference> findByIdNumber(String idNumber) {
            return switch (idNumber) {
              case "8801015009087" -> Optional.of(new CustomerReference("CIF-001", true));
              case "9501015009082" -> Optional.of(new CustomerReference("CIF-002", false));
              default -> Optional.empty();
            };
          }

          @Override
          public HealthStatus checkHealth() {
            return new HealthStatus(true, Instant.now());
          }
        };

    @Test
    @DisplayName("findByIdNumber_existingCustomer_returnsReference")
    void findByIdNumber_existingCustomer_returnsReference() {
      Optional<CustomerInformationService.CustomerReference> result =
          service.findByIdNumber("8801015009087");

      assertThat(result).isPresent();
      assertThat(result.get().cifNumber()).isEqualTo("CIF-001");
      assertThat(result.get().existingCustomer()).isTrue();
    }

    @Test
    @DisplayName("findByIdNumber_unknownIdNumber_returnsEmpty")
    void findByIdNumber_unknownIdNumber_returnsEmpty() {
      Optional<CustomerInformationService.CustomerReference> result =
          service.findByIdNumber("0000000000000");

      assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("checkHealth_available_returnsStatus")
    void checkHealth_available_returnsStatus() {
      CustomerInformationService.HealthStatus status = service.checkHealth();

      assertThat(status.available()).isTrue();
      assertThat(status.lastChecked()).isNotNull();
    }
  }
}
