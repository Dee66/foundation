package com.acmebank.onboarding.infrastructure.adapter.mock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.acmebank.onboarding.application.port.out.VirusScanner;

/**
 * Mock implementation of {@link VirusScanner} for local development.
 *
 * <p>Always returns clean unless the filename contains "eicar" (standard anti-virus test pattern
 * name).
 */
@Component
@Profile("dev")
public class MockVirusScannerAdapter implements VirusScanner {

  private static final Logger log = LoggerFactory.getLogger(MockVirusScannerAdapter.class);
  private static final String SCANNER_NAME = "mock-scanner";

  @Override
  public ScanResult scan(final byte[] data, final String filename, final String contentType) {
    log.info(
        "MOCK: scan - filename={}, contentType={}, size={} bytes",
        filename,
        contentType,
        data != null ? data.length : 0);

    if (filename != null && filename.toLowerCase(java.util.Locale.ROOT).contains("eicar")) {
      log.warn("Mock virus scanner detected EICAR test pattern in filename: {}", filename);
      return ScanResult.infected("EICAR-Test-File", SCANNER_NAME);
    }

    return ScanResult.clean(SCANNER_NAME);
  }
}
