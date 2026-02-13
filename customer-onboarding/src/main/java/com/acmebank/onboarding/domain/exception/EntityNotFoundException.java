package com.acmebank.onboarding.domain.exception;

import java.util.Objects;

/**
 * Thrown when a requested entity cannot be found. Generic version that will be subclassed per
 * aggregate type once the domain model is defined.
 */
public final class EntityNotFoundException extends DomainException {

  private final String entityType;
  private final String identifier;

  public EntityNotFoundException(String entityType, String identifier) {
    super(
        "ENTITY_NOT_FOUND",
        Objects.requireNonNull(entityType, "entityType must not be null")
            + " not found: "
            + Objects.requireNonNull(identifier, "identifier must not be null"));
    this.entityType = entityType;
    this.identifier = identifier;
  }

  public String getEntityType() {
    return entityType;
  }

  public String getIdentifier() {
    return identifier;
  }
}
