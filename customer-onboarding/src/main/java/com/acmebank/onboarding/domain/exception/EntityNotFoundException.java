package com.acmebank.onboarding.domain.exception;

/**
 * Thrown when a requested entity cannot be found.
 * Generic version — will be subclassed per aggregate type once the domain model is defined.
 */
public class EntityNotFoundException extends DomainException {

    private final String entityType;
    private final String identifier;

    public EntityNotFoundException(String entityType, String identifier) {
        super("ENTITY_NOT_FOUND",
                entityType + " not found: " + identifier);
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
