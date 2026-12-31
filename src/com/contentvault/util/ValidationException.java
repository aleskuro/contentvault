package com.contentvault.util;

import java.util.LinkedHashMap;
import java.util.Map;

/** Thrown when input is not acceptable. Holds one clear message per field. */
public class ValidationException extends RuntimeException {

    private final Map<String, String> errors;

    public ValidationException(String field, String message) {
        this(Map.of(field, message));
    }

    public ValidationException(Map<String, String> errors) {
        super(errors.values().iterator().next());
        this.errors = new LinkedHashMap<>(errors);
    }

    /** Messages by field name, in the order they were found. */
    public Map<String, String> getErrors() { return errors; }
}
