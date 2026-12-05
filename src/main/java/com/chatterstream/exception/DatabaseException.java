package com.chatterstream.exception;

/**
 * Thrown when a SQLite/JDBC database operation fails.
 */
public class DatabaseException extends ChatterStreamException {
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }

    public DatabaseException(String message) {
        super(message);
    }
}
