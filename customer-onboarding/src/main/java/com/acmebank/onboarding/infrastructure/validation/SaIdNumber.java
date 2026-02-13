package com.acmebank.onboarding.infrastructure.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a South African ID number is exactly 13 digits and passes the Luhn mod-10 check
 * digit.
 *
 * <p>Format: {@code YYMMDDSSSSCA} where the last digit (A) is the Luhn check digit. Null and blank
 * values are considered valid (use {@code @NotBlank} to enforce presence).
 */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SaIdNumberValidator.class)
@Documented
public @interface SaIdNumber {

  String message() default "{com.acmebank.onboarding.validation.SaIdNumber.message}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
