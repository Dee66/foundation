package com.acmebank.onboarding.infrastructure.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a South African phone number starts with {@code +27} or {@code 0} followed by
 * exactly 9 digits. Whitespace is stripped before validation.
 *
 * <p>Null and blank values are considered valid (use {@code @NotBlank} to enforce presence).
 */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SaPhoneNumberValidator.class)
@Documented
public @interface SaPhoneNumber {

  String message() default "{com.acmebank.onboarding.validation.SaPhoneNumber.message}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
