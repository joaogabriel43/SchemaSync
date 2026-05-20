package com.schemasync.domain.port;

/**
 * Thrown when a SQL migration script cannot be parsed.
 * <p>
 * This is a domain exception — it carries no framework-specific information.
 * Infrastructure implementations (e.g., JSQLParser errors) must be wrapped into this type.
 */
public class MigrationParseException extends RuntimeException {

    public MigrationParseException(String message) {
        super(message);
    }

    public MigrationParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
