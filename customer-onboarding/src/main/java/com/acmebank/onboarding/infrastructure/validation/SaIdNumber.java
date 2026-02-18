package com.acmebank.onboarding.infrastructure.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Validates South African ID number format per Department of Home Affairs specification.
 *
 * <p>Format: {@code YYMMDD GSSS C A Z} (13 digits). Validates date of birth, citizenship digit,
 * and Luhn mod-10 check digit. Null and blank values are considered valid (use {@code @NotBlank} to
 * enforce presence).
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
