package com.chatterstream.exception;

/**
 * Base runtime exception for ChatterStream application errors.
 */
public class ChatterStreamException extends RuntimeException {
    public ChatterStreamException(String message) {
        super(message);
    }

    public ChatterStreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
