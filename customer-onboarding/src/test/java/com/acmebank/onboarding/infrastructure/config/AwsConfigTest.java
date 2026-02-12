package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.acmebank.onboarding.application.port.out.SecretsClient;
import com.acmebank.onboarding.infrastructure.security.AwsSecretsManagerAdapter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

@DisplayName("AwsConfig")
class AwsConfigTest {

    @Nested
    @DisplayName("Bean creation")
    class BeanCreationTests {

        @Test
        @DisplayName("secretsClient creates AwsSecretsManagerAdapter instance")
        void secretsClient_createsAwsSecretsManagerAdapter() {
            var config = new AwsConfig();
            var mockClient = mock(SecretsManagerClient.class);

            SecretsClient result = config.secretsClient(mockClient);

            assertThat(result).isNotNull().isInstanceOf(AwsSecretsManagerAdapter.class);
        }

        @Test
        @DisplayName("secretsManagerClient creates client with endpoint override")
        void secretsManagerClient_withEndpoint_returnsClient() {
            var config = new AwsConfig();
            var props = new AwsProperties("af-south-1", "http://localhost:4566");

            SecretsManagerClient client = config.secretsManagerClient(props);

            assertThat(client).isNotNull();
        }

        @Test
        @DisplayName("secretsManagerClient creates client with blank endpoint (default AWS)")
        void secretsManagerClient_blankEndpoint_returnsClient() {
            var config = new AwsConfig();
            var props = new AwsProperties("af-south-1", "");

            SecretsManagerClient client = config.secretsManagerClient(props);

            assertThat(client).isNotNull();
        }

        @Test
        @DisplayName("secretsManagerClient creates client with null endpoint (default AWS)")
        void secretsManagerClient_nullEndpoint_returnsClient() {
            var config = new AwsConfig();
            var props = new AwsProperties("af-south-1", null);

            SecretsManagerClient client = config.secretsManagerClient(props);

            assertThat(client).isNotNull();
        }
    }

    @Nested
    @DisplayName("Conditional activation")
    class ConditionalActivationTests {

        @Test
        @DisplayName("config is annotated with ConditionalOnProperty for aws.region")
        void config_isConditionalOnAwsRegion() {
            var annotation = AwsConfig.class.getAnnotation(ConditionalOnProperty.class);

            assertThat(annotation).isNotNull();
            assertThat(annotation.name()).contains("aws.region");
        }

        @Test
        @DisplayName("config is not loaded when aws.region is missing")
        void config_notLoaded_whenRegionMissing() {
            new ApplicationContextRunner()
                    .withUserConfiguration(AwsConfig.class)
                    .run(context ->
                            assertThat(context).doesNotHaveBean(AwsConfig.class));
        }
    }

    @Nested
    @DisplayName("AwsProperties record")
    class AwsPropertiesTests {

        @Test
        @DisplayName("binds region and endpoint correctly")
        void awsProperties_bindsRegionAndEndpoint() {
            var props = new AwsProperties("af-south-1", "http://localstack:4566");

            assertThat(props.region()).isEqualTo("af-south-1");
            assertThat(props.endpoint()).isEqualTo("http://localstack:4566");
        }

        @Test
        @DisplayName("endpoint can be empty for production (uses default AWS endpoint)")
        void awsProperties_endpointCanBeEmpty() {
            var props = new AwsProperties("af-south-1", "");

            assertThat(props.region()).isEqualTo("af-south-1");
            assertThat(props.endpoint()).isEmpty();
        }
    }
}
