package com.acmebank.onboarding.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("VirusScanner")
class VirusScannerTest {

  @Nested
  @DisplayName("ScanResult")
  class ScanResultTest {

    @Nested
    @DisplayName("clean factory method")
    class CleanTests {

      @Test
      @DisplayName("creates clean result with no threat")
      void clean_validScanner_createsCleanResult() {
        var result = VirusScanner.ScanResult.clean("ClamAV");

        assertThat(result.clean()).isTrue();
        assertThat(result.threatName()).isNull();
        assertThat(result.scannerName()).isEqualTo("ClamAV");
      }
    }

    @Nested
    @DisplayName("infected factory method")
    class InfectedTests {

      @Test
      @DisplayName("creates infected result with threat name")
      void infected_validArgs_createsInfectedResult() {
        var result = VirusScanner.ScanResult.infected("Trojan.Gen.2", "GuardDuty");

        assertThat(result.clean()).isFalse();
        assertThat(result.threatName()).isEqualTo("Trojan.Gen.2");
        assertThat(result.scannerName()).isEqualTo("GuardDuty");
      }
    }

  }
}
