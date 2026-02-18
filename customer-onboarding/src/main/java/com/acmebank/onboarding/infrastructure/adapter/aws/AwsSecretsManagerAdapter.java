package com.acmebank.onboarding.infrastructure.adapter.aws;

import com.acmebank.onboarding.application.port.out.SecretsClient;
import jakarta.annotation.PostConstruct;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueResponse;
import software.amazon.awssdk.services.secretsmanager.model.ResourceNotFoundException;

/**
 * AWS Secrets Manager adapter with local caching (default TTL: 10 min).
 *
 * <p>Secrets are cached to reduce API calls. Optionally pre-loads bootstrap secrets on startup to
 * avoid first-request latency for critical credentials.
 */
public class AwsSecretsManagerAdapter implements SecretsClient {

  private static final Logger log = LoggerFactory.getLogger(AwsSecretsManagerAdapter.class);

  private static final Duration DEFAULT_CACHE_TTL = Duration.ofMinutes(10);
  private static final int MAX_CACHE_SIZE = 256;

  private final SecretsManagerClient secretsManagerClient;
  private final Duration cacheTtl;
  private final List<String> bootstrapSecretNames;
  private final Clock clock;
  private final Map<String, CachedSecret> cache = new ConcurrentHashMap<>();

  /** Creates an adapter with default cache TTL (10 min) and no bootstrap secrets. */
  public AwsSecretsManagerAdapter(final SecretsManagerClient secretsManagerClient) {
    this(secretsManagerClient, DEFAULT_CACHE_TTL, List.of(), Clock.systemUTC());
  }

  /**
   * Creates an adapter with custom cache TTL, bootstrap secrets, and clock (for testing).
   *
   * @param secretsManagerClient AWS Secrets Manager client
   * @param cacheTtl how long cached secret values remain valid
   * @param bootstrapSecretNames secret names to pre-load on startup
   * @param clock clock for cache timestamp resolution
   */
  public AwsSecretsManagerAdapter(
      final SecretsManagerClient secretsManagerClient,
      final Duration cacheTtl,
      final List<String> bootstrapSecretNames,
      final Clock clock) {
    this.secretsManagerClient = secretsManagerClient;
    this.cacheTtl = cacheTtl;
    this.bootstrapSecretNames = List.copyOf(bootstrapSecretNames);
    this.clock = clock;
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
        log.warn("Failed to pre-load secret '{}': {}", maskSecretName(secretName), ex.getMessage());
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
    if (cached != null && !cached.isExpired(cacheTtl, clock)) {
      log.debug("Cache hit for secret: {}", maskSecretName(secretName));
      return cached.optionalValue();
    }

    log.debug(
        "Cache miss for secret: {}, fetching from AWS Secrets Manager", maskSecretName(secretName));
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

  /** Returns the number of secrets currently in the cache. */
  public int cacheSize() {
    return cache.size();
  }

  private Optional<String> fetchAndCache(final String secretName) {
    try {
      final GetSecretValueRequest request =
          GetSecretValueRequest.builder().secretId(secretName).build();

      final GetSecretValueResponse response = secretsManagerClient.getSecretValue(request);

      final String value = response.secretString();
      if (cache.size() >= MAX_CACHE_SIZE) {
        log.warn("Secret cache at capacity ({}), evicting oldest entry", MAX_CACHE_SIZE);
        cache.entrySet().stream()
            .min(Comparator.comparing(e -> e.getValue().fetchedAt()))
            .ifPresent(oldest -> cache.remove(oldest.getKey()));
      }
      cache.put(secretName, new CachedSecret(value, Instant.now(clock)));

      log.debug("Fetched and cached secret: {}", maskSecretName(secretName));
      return Optional.ofNullable(value);

    } catch (final ResourceNotFoundException ex) {
      log.warn("Secret not found in AWS Secrets Manager: {}", maskSecretName(secretName));
      cache.put(secretName, new CachedSecret(null, Instant.now(clock)));
      return Optional.empty();

    } catch (final SdkException ex) {
      log.error("Error fetching secret '{}': {}", maskSecretName(secretName), ex.getMessage());
      // Use the pre-captured cached local variable (read at method entry in getSecret()) as the
      // stale value — not a fresh cache.get(), which would be null on first-ever fetch failure.
      // The cached variable is passed in from getSecret(); here we re-read via the cache because
      // fetchAndCache receives secretName by value. Use the cache to obtain the stale entry:
      // this is post-fetch so a not-found entry may now be present; use pre-fetch snapshot.
      final CachedSecret staleEntry = cache.get(secretName);
      if (staleEntry != null && staleEntry.value() != null) {
        log.warn("Returning stale cached value for: {}", maskSecretName(secretName));
        return staleEntry.optionalValue();
      }
      return Optional.empty();
    }
  }

  private Optional<CachedSecret> cached(final String secretName) {
    return Optional.ofNullable(cache.get(secretName));
  }

  /** Masks secret name for logging. Shows path structure with masked segments. */
  static String maskSecretName(final String secretName) {
    if (secretName == null) {
      return "null";
    }
    final int lastSlash = secretName.lastIndexOf('/');
    if (lastSlash < 0) {
      return "***[" + secretName.length() + "]";
    }
    return "***/" + secretName.substring(lastSlash + 1);
  }

  /** A cached secret value with its fetch timestamp, used for TTL-based expiry. */
  record CachedSecret(String value, Instant fetchedAt) {

    /** Returns the value as an Optional for callers that need null-safety. */
    Optional<String> optionalValue() {
      return Optional.ofNullable(value);
    }

    boolean isExpired(final Duration ttl, final Clock clock) {
      return Instant.now(clock).isAfter(fetchedAt.plus(ttl));
    }
  }
}
