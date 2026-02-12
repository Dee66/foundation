package com.acmebank.onboarding.infrastructure.validation;

import com.acmebank.onboarding.application.port.in.FileValidator;
import com.acmebank.onboarding.application.port.out.VirusScanner;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * File validator that delegates to a {@link VirusScanner} port.
 *
 * <p>Wraps the virus scanner port as a {@link FileValidator} so it can
 * participate in the validation chain alongside size and content-type checks.</p>
 */
public class VirusScanValidator implements FileValidator {

    private static final Logger log = LoggerFactory.getLogger(VirusScanValidator.class);
    private final VirusScanner virusScanner;

    public VirusScanValidator(VirusScanner virusScanner) {
        if (virusScanner == null) {
            throw new IllegalArgumentException("virusScanner must not be null");
        }
        this.virusScanner = virusScanner;
    }

    @Override
    public ValidationResult validate(byte[] data, String filename, String contentType) {
        VirusScanner.ScanResult result = virusScanner.scan(data, filename, contentType);
        if (!result.clean()) {
            log.warn("Virus detected in file '{}': threat={}, scanner={}",
                    filename, result.threatName(), result.scannerName());
            return ValidationResult.rejected("VIRUS_DETECTED",
                    "File contains malware: " + result.threatName());
        }
        return ValidationResult.ok();
    }
}
