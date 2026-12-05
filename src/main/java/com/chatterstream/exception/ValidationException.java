package com.chatterstream.exception;

/**
 * Thrown when input validation fails.
 */
public class ValidationException extends ChatterStreamException {
    public ValidationException(String message) {
        super(message);
    }
}
