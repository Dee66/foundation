package com.acmebank.onboarding.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * AWS configuration properties bound from the {@code aws.*} prefix.
 *
 * <p>Environment variable mapping (Spring Boot relaxed binding):
 * <ul>
 *   <li>{@code AWS_REGION} maps to {@code aws.region}</li>
 *   <li>{@code AWS_ENDPOINT} maps to {@code aws.endpoint}</li>
 * </ul>
 *
 * @param region   AWS region (e.g., "af-south-1" for Cape Town / POPIA compliance)
 * @param endpoint optional endpoint override for LocalStack (e.g., "http://localstack:4566")
 */
@Validated
@ConfigurationProperties(prefix = "aws")
public record AwsProperties(
        @NotBlank(message = "AWS region must be set (e.g., af-south-1)") String region,
        @DefaultValue("") String endpoint) {
}
