package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.application.port.out.CustomerInformationService.CustomerReference;
import com.acmebank.onboarding.application.port.out.CustomerInformationService.HealthStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

/**
 * Tests for {@link MockCustomerInformationServiceAdapter}.
 */
@DisplayName("MockCustomerInformationServiceAdapter")
class MockCustomerInformationServiceAdapterTest {

    private MockCustomerInformationServiceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new MockCustomerInformationServiceAdapter();
    }

    @Test
    @DisplayName("findByIdNumber returns existing customer for IDs ending in 1111")
    void findByIdNumber_existingCustomer_found() {
        Optional<CustomerReference> result = adapter.findByIdNumber("9901011111111");

        assertThat(result).isPresent();
        assertThat(result.get().cifNumber()).startsWith("CIF-MOCK-");
        assertThat(result.get().existingCustomer()).isTrue();
    }

    @Test
    @DisplayName("findByIdNumber returns empty for normal IDs")
    void findByIdNumber_newCustomer_empty() {
        Optional<CustomerReference> result = adapter.findByIdNumber("9901015800087");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findByIdNumber handles null input")
    void findByIdNumber_null_empty() {
        Optional<CustomerReference> result = adapter.findByIdNumber(null);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("checkHealth returns available")
    void checkHealth_returnsAvailable() {
        HealthStatus health = adapter.checkHealth();

        assertThat(health.available()).isTrue();
        assertThat(health.lastChecked()).isNotNull();
    }
}
