package com.contentvault.util;

/** Thrown when the signed-in user's role does not allow an action. */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
