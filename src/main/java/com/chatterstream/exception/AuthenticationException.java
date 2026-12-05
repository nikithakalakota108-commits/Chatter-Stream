package com.chatterstream.exception;

/**
 * Thrown when authentication or authorization fails.
 */
public class AuthenticationException extends ChatterStreamException {
    public AuthenticationException(String message) {
        super(message);
    }
}
