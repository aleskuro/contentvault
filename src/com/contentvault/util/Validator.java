package com.contentvault.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Collects problems with a form so they can all be shown at once. Call the
 * checks, then {@link #throwIfInvalid()}.
 */
public class Validator {

    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@.]{2,}");

    private final Map<String, String> errors = new LinkedHashMap<>();

    public void check(boolean valid, String field, String message) {
        if (!valid) {
            errors.putIfAbsent(field, message);
        }
    }

    /** Checks required text and returns it without surrounding spaces. */
    public String required(String value, String field, String name, int maxLength) {
        String text = value == null ? "" : value.trim();
        check(!text.isEmpty(), field, name + " cannot be empty");
        check(text.length() <= maxLength, field, name + " can have at most " + maxLength + " characters");
        return text;
    }

    public String email(String value, String field) {
        String text = value == null ? "" : value.trim().toLowerCase();
        check(!text.isEmpty(), field, "Enter your email address");
        check(EMAIL.matcher(text).matches(), field, "Enter an email address like name@example.com");
        return text;
    }

    public void password(String value, String field) {
        check(value != null && value.length() >= 8, field, "Use at least 8 characters");
        check(value != null && value.length() <= 200, field, "Use at most 200 characters");
        check(value != null && value.chars().anyMatch(Character::isLetter) && value.chars().anyMatch(Character::isDigit),
                field, "Use at least one letter and one number");
    }

    /** Runs a parser that throws {@link ValidationException} and keeps its message. */
    public <T> T parse(String field, java.util.function.Supplier<T> parser) {
        try {
            return parser.get();
        } catch (ValidationException problem) {
            errors.putIfAbsent(field, problem.getMessage());
            return null;
        }
    }

    /** Accepts only http and https addresses and adds https:// when it is missing. */
    public String webAddress(String value, String field, boolean isRequired) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            check(!isRequired, field, "Enter the web address");
            return "";
        }
        if (!text.matches("(?i)[a-z][a-z0-9+.-]*:.*") || text.matches("[^/:]+:\\d+.*")) {
            text = "https://" + text;
        }
        try {
            URI address = new URI(text);
            boolean web = "http".equalsIgnoreCase(address.getScheme()) || "https".equalsIgnoreCase(address.getScheme());
            check(web && address.getHost() != null && address.getHost().contains("."), field,
                    "Enter a web address like https://example.com");
        } catch (URISyntaxException badAddress) {
            check(false, field, "That web address contains characters that are not allowed");
        }
        return text;
    }

    public void dateOrder(LocalDate start, LocalDate end, String field) {
        check(start == null || end == null || !end.isBefore(start), field, "The end date must be on or after the start date");
    }

    public boolean isValid() { return errors.isEmpty(); }

    public void throwIfInvalid() {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
