package com.contentvault.view.component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Writes dates the way people say them, such as "Today" or "5 min ago". */
public final class Dates {

    private static final DateTimeFormatter SAME_YEAR = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter OTHER_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private Dates() {
    }

    public static String day(LocalDate date) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), date);
        if (days == 0) {
            return "Today";
        } else if (days == 1) {
            return "Tomorrow";
        } else if (days == -1) {
            return "Yesterday";
        }
        return (Math.abs(days) < 180 ? SAME_YEAR : OTHER_YEAR).format(date);
    }

    public static String fullDay(LocalDate date) {
        return FULL.format(date);
    }

    public static String time(LocalTime time) {
        return TIME.format(time);
    }

    public static String dayAndTime(LocalDate date, LocalTime time) {
        return time == null ? day(date) : day(date) + ", " + time(time);
    }

    public static String ago(LocalDateTime moment) {
        long minutes = Duration.between(moment, LocalDateTime.now()).toMinutes();
        if (minutes < 1) {
            return "Just now";
        } else if (minutes < 60) {
            return minutes + " min ago";
        } else if (moment.toLocalDate().equals(LocalDate.now())) {
            return minutes / 60 + " h ago";
        }
        return day(moment.toLocalDate());
    }

    /** Text from this class for use after another word, such as "Added just now" or "Due tomorrow". */
    public static String inSentence(String text) {
        return text.startsWith("Today") || text.startsWith("Tomorrow") || text.startsWith("Yesterday") || text.equals("Just now")
                ? Character.toLowerCase(text.charAt(0)) + text.substring(1) : text;
    }

    public static String exact(LocalDateTime moment) {
        return OTHER_YEAR.format(moment) + ", " + TIME.format(moment);
    }
}
