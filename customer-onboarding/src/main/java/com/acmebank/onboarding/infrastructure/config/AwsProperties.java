package com.acmebank.onboarding.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * AWS configuration properties bound from the {@code aws.*} prefix. Supports standard Spring Boot
 * relaxed binding (e.g., AWS_REGION env var).
 *
 * @param region AWS region (e.g., "af-south-1" for POPIA compliance)
 * @param endpoint optional endpoint override for LocalStack
 */
@Validated
@ConfigurationProperties(prefix = "aws")
public record AwsProperties(
    @NotBlank(message = "AWS region must be set (e.g., af-south-1)") String region,
    @DefaultValue("") String endpoint) {}
