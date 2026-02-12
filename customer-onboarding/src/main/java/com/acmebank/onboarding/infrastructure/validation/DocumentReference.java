package com.acmebank.onboarding.infrastructure.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates document reference format (UUID).
 */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DocumentReferenceValidator.class)
@Documented
public @interface DocumentReference {

  String message() default "{com.acmebank.onboarding.validation.DocumentReference.message}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
