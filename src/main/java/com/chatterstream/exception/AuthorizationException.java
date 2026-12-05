package com.chatterstream.exception;

/**
 * Thrown when a user attempts an action without ownership or permission.
 */
public class AuthorizationException extends ChatterStreamException {
    public AuthorizationException(String message) {
        super(message);
    }
}
