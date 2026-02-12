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
 * Tests for {@link SqsClientConfig} annotation presence and structure.
 *
 * <p>The actual bean creation requires AWS SDK connectivity, so we verify
 * configuration annotations and conditional activation rather than
 * creating real SQS clients.</p>
 */
@DisplayName("SqsClientConfig")
class SqsClientConfigTest {

    @Nested
    @DisplayName("annotations")
    class AnnotationTests {

        @Test
        @DisplayName("is annotated with @Configuration")
        void class_hasConfigurationAnnotation() {
            assertThat(SqsClientConfig.class.isAnnotationPresent(Configuration.class)).isTrue();
        }

        @Test
        @DisplayName("is conditional on aws.region property")
        void class_isConditionalOnAwsRegion() {
            ConditionalOnProperty annotation = SqsClientConfig.class
                    .getAnnotation(ConditionalOnProperty.class);
            assertThat(annotation).isNotNull();
            assertThat(annotation.name()).contains("aws.region");
        }

        @Test
        @DisplayName("enables AwsProperties configuration properties")
        void class_enablesAwsProperties() {
            EnableConfigurationProperties annotation = SqsClientConfig.class
                    .getAnnotation(EnableConfigurationProperties.class);
            assertThat(annotation).isNotNull();
            assertThat(annotation.value()).contains(AwsProperties.class);
        }

        @Test
        @DisplayName("declares sqsClient bean method")
        void class_declaresSqsClientBeanMethod() throws NoSuchMethodException {
            var method = SqsClientConfig.class.getDeclaredMethod("sqsClient", AwsProperties.class);
            assertThat(method.isAnnotationPresent(Bean.class)).isTrue();
        }
    }
}
