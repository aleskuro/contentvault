package com.contentvault.data;

/** Thrown when the database cannot be read or written. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
