package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tests for {@link SnsClientConfig} annotation presence and structure.
 *
 * <p>The actual bean creation requires AWS SDK connectivity, so we verify
 * configuration annotations and conditional activation rather than
 * creating real SNS clients.</p>
 */
@DisplayName("SnsClientConfig")
class SnsClientConfigTest {

    @Nested
    @DisplayName("annotations")
    class AnnotationTests {

        @Test
        @DisplayName("is annotated with @Configuration")
        void class_hasConfigurationAnnotation() {
            assertThat(SnsClientConfig.class.isAnnotationPresent(Configuration.class)).isTrue();
        }

        @Test
        @DisplayName("is conditional on aws.region property")
        void class_isConditionalOnAwsRegion() {
            ConditionalOnProperty annotation = SnsClientConfig.class
                    .getAnnotation(ConditionalOnProperty.class);
            assertThat(annotation).isNotNull();
            assertThat(annotation.name()).contains("aws.region");
        }

        @Test
        @DisplayName("enables AwsProperties configuration properties")
        void class_enablesAwsProperties() {
            EnableConfigurationProperties annotation = SnsClientConfig.class
                    .getAnnotation(EnableConfigurationProperties.class);
            assertThat(annotation).isNotNull();
            assertThat(annotation.value()).contains(AwsProperties.class);
        }

        @Test
        @DisplayName("declares snsClient bean method")
        void class_declaresSnsClientBeanMethod() throws NoSuchMethodException {
            var method = SnsClientConfig.class.getDeclaredMethod("snsClient", AwsProperties.class);
            assertThat(method.isAnnotationPresent(Bean.class)).isTrue();
        }
    }
}
