package com.acmebank.onboarding.infrastructure.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates Base64 image format.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Base64ImageValidator.class)
@Documented
public @interface Base64Image {

  String message() default "{com.acmebank.onboarding.validation.Base64Image.message}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
