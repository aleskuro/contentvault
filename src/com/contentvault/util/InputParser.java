package com.contentvault.util;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Turns typed text into dates, times and numbers. Every failure becomes a
 * message that says what is wrong and what to type instead.
 */
public final class InputParser {

    public static final int EARLIEST_YEAR = 2000;
    public static final int LATEST_YEAR = 2100;
    private static final int MAX_EFFORT_HOURS = 1000;

    private InputParser() {
    }

    /** Reads a date written as YYYY-MM-DD. Blank text means no date. */
    public static LocalDate parseDate(String text) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return null;
        }
        String[] parts = value.split("[-/.]");
        if (parts.length != 3) {
            throw new ValidationException("date", "Enter the date as year-month-day, like 2027-03-15");
        }
        int year = parsePart(parts[0], "year", "2027");
        int month = parsePart(parts[1], "month", "03");
        int day = parsePart(parts[2], "day", "15");
        if (year < EARLIEST_YEAR || year > LATEST_YEAR) {
            throw new ValidationException("date", "The year must be between " + EARLIEST_YEAR + " and " + LATEST_YEAR);
        }
        if (month < 1 || month > 12) {
            throw new ValidationException("date", "The month must be between 1 and 12");
        }
        try {
            return LocalDate.of(year, month, day);
        } catch (DateTimeException noSuchDay) {
            throw new ValidationException("date", "That month does not have a day " + day);
        }
    }

    private static int parsePart(String text, String name, String example) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException notANumber) {
            throw new ValidationException("date", "The " + name + " must be a number, like " + example);
        }
    }

    /** Reads a time written as HH:MM on a 24-hour clock. Blank text means no time. */
    public static LocalTime parseTime(String text) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return null;
        }
        String[] parts = value.split(":");
        try {
            if (parts.length == 2) {
                return LocalTime.of(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
            }
        } catch (NumberFormatException | DateTimeException invalid) {
            // Falls through to the message below.
        }
        throw new ValidationException("time", "Enter the time as hours and minutes, like 09:30");
    }

    /** Reads an effort estimate in whole hours. Blank text means no estimate. */
    public static Integer parseEffort(String text) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return null;
        }
        int hours;
        try {
            hours = Integer.parseInt(value);
        } catch (NumberFormatException notANumber) {
            throw new ValidationException("effort", "Effort must be a whole number of hours, like 4");
        }
        if (hours < 0) {
            throw new ValidationException("effort", "Effort cannot be negative");
        }
        if (hours > MAX_EFFORT_HOURS) {
            throw new ValidationException("effort", "Effort can be at most " + MAX_EFFORT_HOURS + " hours");
        }
        return hours;
    }
}
