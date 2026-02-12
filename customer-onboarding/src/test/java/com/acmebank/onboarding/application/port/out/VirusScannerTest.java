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

    @Nested
    @DisplayName("Direct construction")
    class DirectConstructionTests {

      @Test
      @DisplayName("construction_preservesAllFields")
      void construction_allFields_preservesValues() {
        var result = new VirusScanner.ScanResult(true, null, "TestScanner");

        assertThat(result.clean()).isTrue();
        assertThat(result.threatName()).isNull();
        assertThat(result.scannerName()).isEqualTo("TestScanner");
      }
    }

    @Nested
    @DisplayName("Record semantics")
    class RecordSemanticsTests {

      @Test
      @DisplayName("equality_sameFields_areEqual")
      void equality_sameFields_areEqual() {
        var a = VirusScanner.ScanResult.clean("ClamAV");
        var b = VirusScanner.ScanResult.clean("ClamAV");

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
      }

      @Test
      @DisplayName("equality_differentFields_areNotEqual")
      void equality_differentFields_areNotEqual() {
        var a = VirusScanner.ScanResult.clean("ClamAV");
        var b = VirusScanner.ScanResult.infected("Virus.X", "ClamAV");

        assertThat(a).isNotEqualTo(b);
      }

      @Test
      @DisplayName("equality_differentScannerName_areNotEqual")
      void equality_differentScannerName_areNotEqual() {
        var a = VirusScanner.ScanResult.clean("ClamAV");
        var b = VirusScanner.ScanResult.clean("GuardDuty");

        assertThat(a).isNotEqualTo(b);
      }
    }
  }
}
