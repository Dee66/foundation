package com.acmebank.onboarding.domain.exception;

/**
 * Thrown when an entity with the same unique identifier already exists.
 *
 * <p>Typically maps to a database uniqueness constraint violation.
 * Translates to HTTP 409 Conflict.</p>
 */
public class DuplicateEntityException extends DomainException {

    private final String entityType;
    private final String identifier;

    /**
     * Constructs a duplicate entity exception.
     *
     * @param entityType the type of entity (e.g., "Application", "Customer")
     * @param identifier the duplicate identifier value
     */
    public DuplicateEntityException(String entityType, String identifier) {
        super("DUPLICATE_ENTITY",
                entityType + " already exists: " + identifier);
        this.entityType = entityType;
        this.identifier = identifier;
    }

    /**
     * Returns the entity type that has a duplicate.
     *
     * @return the entity type name
     */
    public String getEntityType() {
        return entityType;
    }

    /**
     * Returns the identifier that caused the conflict.
     *
     * @return the duplicate identifier
     */
    public String getIdentifier() {
        return identifier;
    }
}
