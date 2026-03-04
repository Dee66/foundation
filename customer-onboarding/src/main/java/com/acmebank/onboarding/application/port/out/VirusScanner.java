package com.acmebank.onboarding.application.port.out;

/**
 * Virus and malware scanning for uploaded files (ClamAV, GuardDuty, etc.).
 *
 * <p>The mock adapter always returns clean during development.
 */
@FunctionalInterface
public interface VirusScanner {

  /**
   * Scans file content for viruses and malware.
   *
   * @param data raw file bytes
   * @param filename original filename for heuristic analysis
   * @param contentType MIME type of the file
   * @return scan result with status and details
   */
  ScanResult scan(byte[] data, String filename, String contentType);

  /**
   * Result of a virus scan operation.
   *
   * @param clean true if no threats were detected
   * @param threatName name of detected threat, null if clean
   * @param scannerName identifier of the scanning engine
   */
  record ScanResult(boolean clean, String threatName, String scannerName) {

    /** Creates a clean scan result. */
    public static ScanResult clean(String scannerName) {
      return new ScanResult(true, null, scannerName);
    }

    /** Creates an infected scan result. */
    public static ScanResult infected(String threatName, String scannerName) {
      return new ScanResult(false, threatName, scannerName);
    }
  }
}
