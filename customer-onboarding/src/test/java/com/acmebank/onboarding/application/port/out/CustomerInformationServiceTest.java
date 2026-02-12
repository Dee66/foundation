package com.acmebank.onboarding.application.port.out;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CustomerInformationService")
class CustomerInformationServiceTest {

    @Nested
    @DisplayName("CustomerReference")
    class CustomerReferenceTest {

        @Test
        @DisplayName("construction_existingCustomer_preservesAllFields")
        void construction_existingCustomer_preservesAllFields() {
            var ref = new CustomerInformationService.CustomerReference("CIF-123456", true);

            assertThat(ref.cifNumber()).isEqualTo("CIF-123456");
            assertThat(ref.existingCustomer()).isTrue();
        }

        @Test
        @DisplayName("construction_newCustomer_preservesAllFields")
        void construction_newCustomer_preservesAllFields() {
            var ref = new CustomerInformationService.CustomerReference("CIF-789012", false);

            assertThat(ref.cifNumber()).isEqualTo("CIF-789012");
            assertThat(ref.existingCustomer()).isFalse();
        }

        @Test
        @DisplayName("equality_sameFields_areEqual")
        void equality_sameFields_areEqual() {
            var a = new CustomerInformationService.CustomerReference("CIF-100", true);
            var b = new CustomerInformationService.CustomerReference("CIF-100", true);

            assertThat(a).isEqualTo(b);
            assertThat(a.hashCode()).isEqualTo(b.hashCode());
        }

        @Test
        @DisplayName("equality_differentFields_areNotEqual")
        void equality_differentFields_areNotEqual() {
            var a = new CustomerInformationService.CustomerReference("CIF-100", true);
            var b = new CustomerInformationService.CustomerReference("CIF-200", true);

            assertThat(a).isNotEqualTo(b);
        }
    }

    @Nested
    @DisplayName("HealthStatus")
    class HealthStatusTest {

        @Test
        @DisplayName("construction_available_preservesAllFields")
        void construction_available_preservesAllFields() {
            Instant now = Instant.now();
            var status = new CustomerInformationService.HealthStatus(true, now);

            assertThat(status.available()).isTrue();
            assertThat(status.lastChecked()).isEqualTo(now);
        }

        @Test
        @DisplayName("construction_unavailable_preservesAllFields")
        void construction_unavailable_preservesAllFields() {
            Instant now = Instant.now();
            var status = new CustomerInformationService.HealthStatus(false, now);

            assertThat(status.available()).isFalse();
        }
    }

    @Nested
    @DisplayName("Lambda implementation")
    class LambdaImplementationTest {

        private final CustomerInformationService service = new CustomerInformationService() {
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
