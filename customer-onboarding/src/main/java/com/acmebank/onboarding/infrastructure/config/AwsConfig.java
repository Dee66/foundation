package com.acmebank.onboarding.infrastructure.config;

import com.acmebank.onboarding.application.port.out.SecretsClient;
import com.acmebank.onboarding.infrastructure.adapter.aws.AwsSecretsManagerAdapter;
import java.net.URI;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

/**
 * AWS Secrets Manager configuration, active when {@code aws.region} is set. Creates the SDK client
 * (with optional LocalStack endpoint override) and the {@link SecretsClient} port.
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
  @Bean(destroyMethod = "close")
  SecretsManagerClient secretsManagerClient(final AwsProperties awsProperties) {
    var builder = SecretsManagerClient.builder().region(Region.of(awsProperties.region()));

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
  @ConditionalOnMissingBean(SecretsClient.class)
  SecretsClient secretsClient(final SecretsManagerClient secretsManagerClient) {
    return new AwsSecretsManagerAdapter(secretsManagerClient);
  }
}
