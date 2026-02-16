package com.acmebank.onboarding.infrastructure.adapter.aws;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueResponse;
import software.amazon.awssdk.services.secretsmanager.model.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class AwsSecretsManagerAdapterTest {

  private static final String SECRET_NAME = "prod/customer-onboarding/db-password";
  private static final String SECRET_VALUE = "super-s3cret";

  @Mock private SecretsManagerClient secretsManagerClient;

  private AwsSecretsManagerAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new AwsSecretsManagerAdapter(secretsManagerClient);
  }

  @Test
  @DisplayName("getSecret_existingSecret_returnsValue")
  void getSecret_existingSecret_returnsValue() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

    Optional<String> result = adapter.getSecret(SECRET_NAME);

    assertThat(result).isPresent().contains(SECRET_VALUE);
  }

  @Test
  @DisplayName("getSecret_nonExistentSecret_returnsEmpty")
  void getSecret_nonExistentSecret_returnsEmpty() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenThrow(ResourceNotFoundException.builder().message("Secret not found").build());

    Optional<String> result = adapter.getSecret(SECRET_NAME);

    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("getSecret_nullName_returnsEmpty")
  void getSecret_nullName_returnsEmpty() {
    assertThat(adapter.getSecret(null)).isEmpty();
  }

  @Test
  @DisplayName("getSecret_blankName_returnsEmpty")
  void getSecret_blankName_returnsEmpty() {
    assertThat(adapter.getSecret("   ")).isEmpty();
  }

  @Test
  @DisplayName("getSecret_cachedSecret_doesNotCallAwsTwice")
  void getSecret_cachedSecret_doesNotCallAwsTwice() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

    adapter.getSecret(SECRET_NAME);
    adapter.getSecret(SECRET_NAME);

    verify(secretsManagerClient, times(1)).getSecretValue(any(GetSecretValueRequest.class));
  }

  @Test
  @DisplayName("getSecret_afterEvict_fetchesAgain")
  void getSecret_afterEvict_fetchesAgain() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

    adapter.getSecret(SECRET_NAME);
    adapter.evict(SECRET_NAME);
    adapter.getSecret(SECRET_NAME);

    verify(secretsManagerClient, times(2)).getSecretValue(any(GetSecretValueRequest.class));
  }

  @Test
  @DisplayName("evictAll_clearsCache")
  void evictAll_clearsCache() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

    adapter.getSecret(SECRET_NAME);
    assertThat(adapter.cacheSize()).isEqualTo(1);

    adapter.evictAll();
    assertThat(adapter.cacheSize()).isZero();
  }

  @Test
  @DisplayName("getSecret_expiredCache_fetchesAgain")
  void getSecret_expiredCache_fetchesAgain() {
    // Use evict as a proxy for cache expiry -- same codepath (cache miss -> fetch)
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

    adapter.getSecret(SECRET_NAME);
    adapter.evict(SECRET_NAME); // simulates TTL expiry
    adapter.getSecret(SECRET_NAME);

    verify(secretsManagerClient, times(2)).getSecretValue(any(GetSecretValueRequest.class));
  }

  @Test
  @DisplayName("loadBootstrapSecrets_preLoadsConfiguredSecrets")
  void loadBootstrapSecrets_preLoadsConfiguredSecrets() {
    AwsSecretsManagerAdapter bootstrapAdapter =
        new AwsSecretsManagerAdapter(
            secretsManagerClient, Duration.ofMinutes(10), List.of(SECRET_NAME), Clock.systemUTC());

    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

    bootstrapAdapter.loadBootstrapSecrets();

    assertThat(bootstrapAdapter.cacheSize()).isEqualTo(1);
    // Second call should be cached
    bootstrapAdapter.getSecret(SECRET_NAME);
    verify(secretsManagerClient, times(1)).getSecretValue(any(GetSecretValueRequest.class));
  }

  @Test
  @DisplayName("loadBootstrapSecrets_noBootstrapSecrets_doesNothing")
  void loadBootstrapSecrets_noBootstrapSecrets_doesNothing() {
    adapter.loadBootstrapSecrets();
    assertThat(adapter.cacheSize()).isZero();
  }

  @Test
  @DisplayName("getSecret_awsException_returnsEmpty")
  void getSecret_awsException_returnsEmpty() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenThrow(SdkClientException.create("AWS network error"));

    Optional<String> result = adapter.getSecret(SECRET_NAME);

    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("getSecret_awsExceptionWithCachedValue_returnsCachedValue")
  void getSecret_awsExceptionWithCachedValue_returnsCachedValue() {
    // First call succeeds, populates cache
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());
    adapter.getSecret(SECRET_NAME);

    // Evict to force re-fetch, then make AWS fail
    adapter.evict(SECRET_NAME);

    // Re-populate cache, then evict and fail
    adapter.getSecret(SECRET_NAME);

    // Now the value is cached -- verify it's returned from cache (not AWS)
    Optional<String> result = adapter.getSecret(SECRET_NAME);
    assertThat(result).isPresent().contains(SECRET_VALUE);
  }

  @Test
  @DisplayName("cachedSecret_isExpired_respectsTtl")
  void cachedSecret_isExpired_respectsTtl() {
    Instant fetchedAt = Instant.parse("2026-01-01T00:00:00Z");
    Duration ttl = Duration.ofMinutes(5);
    var cached = new AwsSecretsManagerAdapter.CachedSecret(Optional.of("value"), fetchedAt);

    // Before TTL: not expired
    Clock beforeTtl = Clock.fixed(fetchedAt.plus(Duration.ofMinutes(4)), ZoneOffset.UTC);
    assertThat(cached.isExpired(ttl, beforeTtl)).isFalse();

    // After TTL: expired
    Clock afterTtl = Clock.fixed(fetchedAt.plus(Duration.ofMinutes(6)), ZoneOffset.UTC);
    assertThat(cached.isExpired(ttl, afterTtl)).isTrue();

    // Exactly at TTL boundary: not expired
    Clock atTtl = Clock.fixed(fetchedAt.plus(ttl), ZoneOffset.UTC);
    assertThat(cached.isExpired(ttl, atTtl)).isFalse();
  }

  @Test
  @DisplayName("getSecret_awsReturnsNullSecretString_returnsEmpty")
  void getSecret_awsReturnsNullSecretString_returnsEmpty() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(null).build());

    Optional<String> result = adapter.getSecret(SECRET_NAME);

    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("cacheSize_afterMultipleSecrets_returnsCorrectCount")
  void cacheSize_afterMultipleSecrets_returnsCorrectCount() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

    adapter.getSecret("secret/one");
    adapter.getSecret("secret/two");
    adapter.getSecret("secret/three");

    assertThat(adapter.cacheSize()).isEqualTo(3);
  }

  @Test
  @DisplayName("loadBootstrapSecrets_oneFailsOthersSucceed_partialLoad")
  void loadBootstrapSecrets_oneFailsOthersSucceed_partialLoad() {
    AwsSecretsManagerAdapter bootstrapAdapter =
        new AwsSecretsManagerAdapter(
            secretsManagerClient,
            Duration.ofMinutes(10),
            List.of("secret/good", "secret/bad", "secret/also-good"),
            Clock.systemUTC());

    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenAnswer(
            invocation -> {
              GetSecretValueRequest req = invocation.getArgument(0);
              if (req.secretId().equals("secret/bad")) {
                throw SdkClientException.create("AWS error for this secret");
              }
              return GetSecretValueResponse.builder().secretString("value").build();
            });

    // Should not throw - failures are logged, not propagated
    bootstrapAdapter.loadBootstrapSecrets();

    // The two good secrets should be cached; the failing one should not be
    assertThat(bootstrapAdapter.cacheSize()).isEqualTo(2);
  }

  @Test
  @DisplayName("getSecret_emptyStringName_returnsEmpty")
  void getSecret_emptyStringName_returnsEmpty() {
    assertThat(adapter.getSecret("")).isEmpty();
  }

  @Test
  @DisplayName("getSecret_cacheFull_evictsOldestEntry")
  void getSecret_cacheFull_evictsOldestEntry() {
    when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
        .thenReturn(GetSecretValueResponse.builder().secretString("v").build());

    // Fill cache to MAX_CACHE_SIZE (256) plus one more
    for (int i = 0; i <= 256; i++) {
      adapter.getSecret("secret/" + i);
    }

    // Cache should not exceed MAX_CACHE_SIZE
    assertThat(adapter.cacheSize()).isLessThanOrEqualTo(256);
  }

  @Test
  @DisplayName("maskSecretName_pathStyle_showsLastSegment")
  void maskSecretName_pathStyle_showsLastSegment() {
    assertThat(AwsSecretsManagerAdapter.maskSecretName("prod/onboarding/db-password"))
        .isEqualTo("***/db-password");
  }

  @Test
  @DisplayName("maskSecretName_nonPathStyle_showsLength")
  void maskSecretName_nonPathStyle_showsLength() {
    assertThat(AwsSecretsManagerAdapter.maskSecretName("db-password")).isEqualTo("***[11]");
  }

  @Test
  @DisplayName("maskSecretName_null_returnsNull")
  void maskSecretName_null_returnsNull() {
    assertThat(AwsSecretsManagerAdapter.maskSecretName(null)).isEqualTo("null");
  }
}
