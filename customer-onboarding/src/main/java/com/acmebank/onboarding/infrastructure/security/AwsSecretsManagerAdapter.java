package com.acmebank.onboarding.infrastructure.security;

import com.acmebank.onboarding.application.port.out.SecretsClient;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueResponse;
import software.amazon.awssdk.services.secretsmanager.model.ResourceNotFoundException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AWS Secrets Manager adapter with local caching (default TTL: 10 min).
 *
 * Secrets are cached to reduce API calls. Optionally pre-loads bootstrap secrets
 * on startup to avoid first-request latency for critical credentials.
 */
public class AwsSecretsManagerAdapter implements SecretsClient {

    private static final Logger log = LoggerFactory.getLogger(AwsSecretsManagerAdapter.class);

    private static final Duration DEFAULT_CACHE_TTL = Duration.ofMinutes(10);

    private final SecretsManagerClient secretsManagerClient;
    private final Duration cacheTtl;
    private final List<String> bootstrapSecretNames;
    private final Map<String, CachedSecret> cache = new ConcurrentHashMap<>();

    public AwsSecretsManagerAdapter(final SecretsManagerClient secretsManagerClient) {
        this(secretsManagerClient, DEFAULT_CACHE_TTL, List.of());
    }

    public AwsSecretsManagerAdapter(
            final SecretsManagerClient secretsManagerClient,
            final Duration cacheTtl,
            final List<String> bootstrapSecretNames) {
        this.secretsManagerClient = secretsManagerClient;
        this.cacheTtl = cacheTtl;
        this.bootstrapSecretNames = List.copyOf(bootstrapSecretNames);
    }

    /** Pre-loads bootstrap secrets on startup. Failures are logged, not thrown. */
    @PostConstruct
    void loadBootstrapSecrets() {
        if (bootstrapSecretNames.isEmpty()) {
            log.debug("No bootstrap secrets configured");
            return;
        }

        log.info("Pre-loading {} bootstrap secret(s)", bootstrapSecretNames.size());
        for (final String secretName : bootstrapSecretNames) {
            try {
                getSecret(secretName);
                log.debug("Pre-loaded secret: {}", maskSecretName(secretName));
            } catch (final Exception ex) {
                log.warn("Failed to pre-load secret '{}': {}",
                        maskSecretName(secretName), ex.getMessage());
            }
        }
    }

    @Override
    public Optional<String> getSecret(final String secretName) {
        if (secretName == null || secretName.isBlank()) {
            log.warn("Attempted to retrieve secret with null or blank name");
            return Optional.empty();
        }

        final CachedSecret cached = cache.get(secretName);
        if (cached != null && !cached.isExpired(cacheTtl)) {
            log.debug("Cache hit for secret: {}", maskSecretName(secretName));
            return cached.value();
        }

        log.debug("Cache miss for secret: {}, fetching from AWS Secrets Manager",
                maskSecretName(secretName));
        return fetchAndCache(secretName);
    }

    /** Evicts a secret from cache, forcing fresh fetch on next access. */
    public void evict(final String secretName) {
        cache.remove(secretName);
        log.debug("Evicted secret from cache: {}", maskSecretName(secretName));
    }

    /** Evicts all cached secrets. */
    public void evictAll() {
        cache.clear();
        log.info("Evicted all secrets from cache");
    }

    public int cacheSize() {
        return cache.size();
    }

    private Optional<String> fetchAndCache(final String secretName) {
        try {
            final GetSecretValueRequest request = GetSecretValueRequest.builder()
                    .secretId(secretName)
                    .build();

            final GetSecretValueResponse response =
                    secretsManagerClient.getSecretValue(request);

            final String value = response.secretString();
            cache.put(secretName, new CachedSecret(Optional.ofNullable(value), Instant.now()));

            log.debug("Fetched and cached secret: {}", maskSecretName(secretName));
            return Optional.ofNullable(value);

        } catch (final ResourceNotFoundException ex) {
            log.warn("Secret not found in AWS Secrets Manager: {}", maskSecretName(secretName));
            cache.put(secretName, new CachedSecret(Optional.empty(), Instant.now()));
            return Optional.empty();

        } catch (final SdkException ex) {
            log.error("Error fetching secret '{}': {}",
                    maskSecretName(secretName), ex.getMessage());
            // Return stale cached value if available, otherwise empty
            if (cached(secretName).isPresent()) {
                log.warn("Returning stale cached value for: {}", maskSecretName(secretName));
                return cached(secretName).get().value();
            }
            return Optional.empty();
        }
    }

    private Optional<CachedSecret> cached(final String secretName) {
        return Optional.ofNullable(cache.get(secretName));
    }

    /** Masks secret name for logging — shows only last path segment. */
    private static String maskSecretName(final String secretName) {
        if (secretName == null) {
            return "null";
        }
        final int lastSlash = secretName.lastIndexOf('/');
        if (lastSlash < 0) {
            return "***";
        }
        return "***/" + secretName.substring(lastSlash + 1);
    }

    record CachedSecret(Optional<String> value, Instant fetchedAt) {

        boolean isExpired(final Duration ttl) {
            return Instant.now().isAfter(fetchedAt.plus(ttl));
        }
    }
}
