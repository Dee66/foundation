package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.SecretsClient;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * In-memory {@link SecretsClient} for the dev profile. Pre-loads one default secret
 * ({@code db-credentials}). No real AWS calls.
 */
@Component
@Profile("dev")
public class MockSecretsClientAdapter implements SecretsClient {

  private static final Logger log = LoggerFactory.getLogger(MockSecretsClientAdapter.class);

  private final Map<String, String> store = new ConcurrentHashMap<>();

  /** Pre-loads default development secrets. */
  public MockSecretsClientAdapter() {
    store.put("dev/customer-onboarding/db-password", "dev-password");
    log.info("MOCK: SecretsClient initialized with {} default secret(s)", store.size());
  }

  @Override
  public Optional<String> getSecret(final String secretName) {
    if (secretName == null || secretName.isBlank()) {
      return Optional.empty();
    }
    String value = store.get(secretName);
    log.debug("MOCK: getSecret - name={}, found={}", secretName, value != null);
    return Optional.ofNullable(value);
  }

  /** Stores a secret (for test setup). */
  void putSecret(final String secretName, final String value) {
    store.put(secretName, value);
  }

  int size() {
    return store.size();
  }

  void clear() {
    store.clear();
  }
}
