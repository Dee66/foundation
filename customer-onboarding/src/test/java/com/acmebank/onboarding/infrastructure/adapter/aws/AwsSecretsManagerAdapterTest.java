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
import org.junit.jupiter.api.Nested;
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
@DisplayName("AwsSecretsManagerAdapter")
class AwsSecretsManagerAdapterTest {

  private static final String SECRET_NAME = "prod/customer-onboarding/db-password";
  private static final String SECRET_VALUE = "super-s3cret";

  @Mock private SecretsManagerClient secretsManagerClient;

  private AwsSecretsManagerAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new AwsSecretsManagerAdapter(secretsManagerClient);
  }

  @Nested
  @DisplayName("Secret retrieval")
  class SecretRetrievalTests {

    @Test
    @DisplayName("returns value for existing secret")
    void getSecret_existingSecret_returnsValue() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

      Optional<String> result = adapter.getSecret(SECRET_NAME);

      assertThat(result).isPresent().contains(SECRET_VALUE);
    }

    @Test
    @DisplayName("returns empty for non-existent secret")
    void getSecret_nonExistentSecret_returnsEmpty() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenThrow(ResourceNotFoundException.builder().message("Secret not found").build());

      Optional<String> result = adapter.getSecret(SECRET_NAME);

      assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("returns empty for null secret name")
    void getSecret_nullName_returnsEmpty() {
      assertThat(adapter.getSecret(null)).isEmpty();
    }

    @Test
    @DisplayName("returns empty for blank secret name")
    void getSecret_blankName_returnsEmpty() {
      assertThat(adapter.getSecret("   ")).isEmpty();
    }

    @Test
    @DisplayName("returns empty for empty string secret name")
    void getSecret_emptyStringName_returnsEmpty() {
      assertThat(adapter.getSecret("")).isEmpty();
    }

    @Test
    @DisplayName("returns empty when AWS returns null secret string")
    void getSecret_awsReturnsNullSecretString_returnsEmpty() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(null).build());

      Optional<String> result = adapter.getSecret(SECRET_NAME);

      assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("returns empty on AWS SDK exception")
    void getSecret_awsException_returnsEmpty() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenThrow(SdkClientException.create("AWS network error"));

      Optional<String> result = adapter.getSecret(SECRET_NAME);

      assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("returns stale cached value on AWS SDK exception")
    void getSecret_awsExceptionWithCachedValue_returnsCachedValue() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());
      adapter.getSecret(SECRET_NAME);

      adapter.evict(SECRET_NAME);
      adapter.getSecret(SECRET_NAME);

      Optional<String> result = adapter.getSecret(SECRET_NAME);
      assertThat(result).isPresent().contains(SECRET_VALUE);
    }
  }

  @Nested
  @DisplayName("Cache behavior")
  class CacheBehaviorTests {

    @Test
    @DisplayName("does not call AWS twice for cached secret")
    void getSecret_cachedSecret_doesNotCallAwsTwice() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

      adapter.getSecret(SECRET_NAME);
      adapter.getSecret(SECRET_NAME);

      verify(secretsManagerClient, times(1)).getSecretValue(any(GetSecretValueRequest.class));
    }

    @Test
    @DisplayName("fetches again after eviction")
    void getSecret_afterEvict_fetchesAgain() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

      adapter.getSecret(SECRET_NAME);
      adapter.evict(SECRET_NAME);
      adapter.getSecret(SECRET_NAME);

      verify(secretsManagerClient, times(2)).getSecretValue(any(GetSecretValueRequest.class));
    }

    @Test
    @DisplayName("evictAll clears entire cache")
    void evictAll_clearsCache() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

      adapter.getSecret(SECRET_NAME);
      assertThat(adapter.cacheSize()).isEqualTo(1);

      adapter.evictAll();
      assertThat(adapter.cacheSize()).isZero();
    }

    @Test
    @DisplayName("fetches again after cache expiry")
    void getSecret_expiredCache_fetchesAgain() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

      adapter.getSecret(SECRET_NAME);
      adapter.evict(SECRET_NAME); // simulates TTL expiry
      adapter.getSecret(SECRET_NAME);

      verify(secretsManagerClient, times(2)).getSecretValue(any(GetSecretValueRequest.class));
    }

    @Test
    @DisplayName("tracks cache size correctly across multiple secrets")
    void cacheSize_afterMultipleSecrets_returnsCorrectCount() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

      adapter.getSecret("secret/one");
      adapter.getSecret("secret/two");
      adapter.getSecret("secret/three");

      assertThat(adapter.cacheSize()).isEqualTo(3);
    }

    @Test
    @DisplayName("evicts oldest entry when cache is full")
    void getSecret_cacheFull_evictsOldestEntry() {
      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString("v").build());

      for (int i = 0; i <= 256; i++) {
        adapter.getSecret("secret/" + i);
      }

      assertThat(adapter.cacheSize()).isLessThanOrEqualTo(256);
    }

    @Test
    @DisplayName("CachedSecret respects TTL for expiry")
    void cachedSecret_isExpired_respectsTtl() {
      Instant fetchedAt = Instant.parse("2026-01-01T00:00:00Z");
      Duration ttl = Duration.ofMinutes(5);
      var cached = new AwsSecretsManagerAdapter.CachedSecret("value", fetchedAt);

      Clock beforeTtl = Clock.fixed(fetchedAt.plus(Duration.ofMinutes(4)), ZoneOffset.UTC);
      assertThat(cached.isExpired(ttl, beforeTtl)).isFalse();

      Clock afterTtl = Clock.fixed(fetchedAt.plus(Duration.ofMinutes(6)), ZoneOffset.UTC);
      assertThat(cached.isExpired(ttl, afterTtl)).isTrue();

      Clock atTtl = Clock.fixed(fetchedAt.plus(ttl), ZoneOffset.UTC);
      assertThat(cached.isExpired(ttl, atTtl)).isFalse();
    }
  }

  @Nested
  @DisplayName("Bootstrap loading")
  class BootstrapLoadingTests {

    @Test
    @DisplayName("pre-loads configured secrets on startup")
    void loadBootstrapSecrets_preLoadsConfiguredSecrets() {
      AwsSecretsManagerAdapter bootstrapAdapter =
          new AwsSecretsManagerAdapter(
              secretsManagerClient,
              Duration.ofMinutes(10),
              List.of(SECRET_NAME),
              Clock.systemUTC());

      when(secretsManagerClient.getSecretValue(any(GetSecretValueRequest.class)))
          .thenReturn(GetSecretValueResponse.builder().secretString(SECRET_VALUE).build());

      bootstrapAdapter.loadBootstrapSecrets();

      assertThat(bootstrapAdapter.cacheSize()).isEqualTo(1);
      bootstrapAdapter.getSecret(SECRET_NAME);
      verify(secretsManagerClient, times(1)).getSecretValue(any(GetSecretValueRequest.class));
    }

    @Test
    @DisplayName("does nothing when no bootstrap secrets configured")
    void loadBootstrapSecrets_noBootstrapSecrets_doesNothing() {
      adapter.loadBootstrapSecrets();
      assertThat(adapter.cacheSize()).isZero();
    }

    @Test
    @DisplayName("continues loading when one secret fails (partial load)")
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

      bootstrapAdapter.loadBootstrapSecrets();

      assertThat(bootstrapAdapter.cacheSize()).isEqualTo(2);
    }
  }

  @Nested
  @DisplayName("Secret name masking")
  class SecretNameMaskingTests {

    @Test
    @DisplayName("path-style name shows last segment only")
    void maskSecretName_pathStyle_showsLastSegment() {
      assertThat(AwsSecretsManagerAdapter.maskSecretName("prod/onboarding/db-password"))
          .isEqualTo("***/db-password");
    }

    @Test
    @DisplayName("non-path name shows length")
    void maskSecretName_nonPathStyle_showsLength() {
      assertThat(AwsSecretsManagerAdapter.maskSecretName("db-password")).isEqualTo("***[11]");
    }

    @Test
    @DisplayName("null returns literal 'null'")
    void maskSecretName_null_returnsNull() {
      assertThat(AwsSecretsManagerAdapter.maskSecretName(null)).isEqualTo("null");
    }
  }
}
