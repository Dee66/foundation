package com.acmebank.onboarding.infrastructure.config;

import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * AWS SQS client configuration.
 *
 * <p>Activated when {@code aws.region} is set. Creates an {@link SqsClient}
 * for consuming messages from SQS queues as part of the confirmed
 * SNS→SQS asynchronous messaging pattern (DHA integration).</p>
 *
 * <p>In local dev, connects to LocalStack via the endpoint override in
 * {@link AwsProperties}. In staging/prod, uses the default AWS endpoint
 * with IAM role-based authentication.</p>
 *
 * @see AwsProperties
 */
@Configuration
@ConditionalOnProperty(name = "aws.region")
@EnableConfigurationProperties(AwsProperties.class)
public class SqsClientConfig {

    private static final Logger log = LoggerFactory.getLogger(SqsClientConfig.class);

    /**
     * Creates the AWS SQS client.
     *
     * @param awsProperties AWS configuration (region + optional endpoint override)
     * @return configured {@link SqsClient}
     */
    @Bean
    SqsClient sqsClient(final AwsProperties awsProperties) {
        var builder = SqsClient.builder()
                .region(Region.of(awsProperties.region()));

        if (awsProperties.endpoint() != null && !awsProperties.endpoint().isBlank()) {
            builder.endpointOverride(URI.create(awsProperties.endpoint()));
            log.info("SQS client configured with endpoint override: {}", awsProperties.endpoint());
        }

        log.info("SQS client configured for region: {}", awsProperties.region());
        return builder.build();
    }
}
