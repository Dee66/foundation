package com.acmebank.onboarding.infrastructure.config;

import com.acmebank.onboarding.application.port.out.SecretsClient;
import com.acmebank.onboarding.infrastructure.security.AwsSecretsManagerAdapter;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

import java.net.URI;

/**
 * AWS Secrets Manager configuration.
 *
 * <p>Activated only when {@code aws.region} is set (via property or environment variable).
 * Creates:
 * <ul>
 *   <li>{@link SecretsManagerClient} — AWS SDK client (supports LocalStack via endpoint override)</li>
 *   <li>{@link SecretsClient} — application port backed by {@link AwsSecretsManagerAdapter}</li>
 * </ul>
 *
 * <p>In local development (docker-compose), the endpoint is overridden to LocalStack.
 * In staging/production, the endpoint uses the default AWS service endpoint.
 */
@Configuration
@ConditionalOnProperty(name = "aws.region")
@EnableConfigurationProperties(AwsProperties.class)
public class AwsConfig {

    /**
     * Creates the AWS Secrets Manager SDK client.
     *
     * @param awsProperties AWS configuration (region + optional endpoint override)
     * @return configured {@link SecretsManagerClient}
     */
    @Bean
    SecretsManagerClient secretsManagerClient(final AwsProperties awsProperties) {
        var builder = SecretsManagerClient.builder()
                .region(Region.of(awsProperties.region()));

        if (awsProperties.endpoint() != null && !awsProperties.endpoint().isBlank()) {
            builder.endpointOverride(URI.create(awsProperties.endpoint()));
        }

        return builder.build();
    }

    /**
     * Creates the application-layer secrets client backed by AWS Secrets Manager.
     *
     * @param secretsManagerClient the AWS SDK client
     * @return {@link SecretsClient} port implementation
     */
    @Bean
    SecretsClient secretsClient(final SecretsManagerClient secretsManagerClient) {
        return new AwsSecretsManagerAdapter(secretsManagerClient);
    }
}
