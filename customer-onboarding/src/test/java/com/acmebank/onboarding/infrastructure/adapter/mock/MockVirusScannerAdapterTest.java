package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.application.port.out.VirusScanner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("MockVirusScannerAdapter")
class MockVirusScannerAdapterTest {

    private MockVirusScannerAdapter scanner;

    @BeforeEach
    void setUp() {
        scanner = new MockVirusScannerAdapter();
    }

    @Nested
    @DisplayName("scan()")
    class ScanTests {

        @Test
        @DisplayName("returns clean for normal files")
        void scan_normalFile_clean() {
            VirusScanner.ScanResult result = scanner.scan(
                    "hello".getBytes(), "document.pdf", "application/pdf");

            assertThat(result.clean()).isTrue();
            assertThat(result.threatName()).isNull();
            assertThat(result.scannerName()).isEqualTo("mock-scanner");
        }

        @Test
        @DisplayName("detects EICAR test pattern in filename")
        void scan_eicarFilename_infected() {
            VirusScanner.ScanResult result = scanner.scan(
                    "test".getBytes(), "eicar_test.txt", "text/plain");

            assertThat(result.clean()).isFalse();
            assertThat(result.threatName()).isEqualTo("EICAR-Test-File");
            assertThat(result.scannerName()).isEqualTo("mock-scanner");
        }

        @Test
        @DisplayName("EICAR detection is case-insensitive")
        void scan_eicarUpperCase_infected() {
            VirusScanner.ScanResult result = scanner.scan(
                    "test".getBytes(), "MY_EICAR_FILE.exe", "application/octet-stream");

            assertThat(result.clean()).isFalse();
        }

        @Test
        @DisplayName("handles null filename gracefully")
        void scan_nullFilename_clean() {
            VirusScanner.ScanResult result = scanner.scan(
                    "data".getBytes(), null, "application/pdf");

            assertThat(result.clean()).isTrue();
        }

        @Test
        @DisplayName("handles null data gracefully")
        void scan_nullData_clean() {
            VirusScanner.ScanResult result = scanner.scan(
                    null, "file.pdf", "application/pdf");

            assertThat(result.clean()).isTrue();
        }
    }

    @Nested
    @DisplayName("ScanResult factory methods")
    class ScanResultTests {

        @Test
        @DisplayName("clean() creates clean result")
        void clean_createsCleanResult() {
            var result = VirusScanner.ScanResult.clean("test-scanner");

            assertThat(result.clean()).isTrue();
            assertThat(result.threatName()).isNull();
            assertThat(result.scannerName()).isEqualTo("test-scanner");
        }

        @Test
        @DisplayName("infected() creates infected result")
        void infected_createsInfectedResult() {
            var result = VirusScanner.ScanResult.infected("Trojan.Gen", "test-scanner");

            assertThat(result.clean()).isFalse();
            assertThat(result.threatName()).isEqualTo("Trojan.Gen");
            assertThat(result.scannerName()).isEqualTo("test-scanner");
        }
    }
}
