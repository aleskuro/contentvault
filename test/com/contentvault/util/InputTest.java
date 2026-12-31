package com.contentvault.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class InputTest {

    private static String messageOf(Runnable action) {
        try {
            action.run();
        } catch (ValidationException problem) {
            return problem.getMessage();
        }
        fail("Expected a validation message");
        return null;
    }

    @Test
    public void datesAreRead() {
        assertEquals(LocalDate.of(2027, 3, 15), InputParser.parseDate(" 2027-03-15 "));
        assertEquals(LocalDate.of(2027, 3, 5), InputParser.parseDate("2027/3/5"));
        assertNull(InputParser.parseDate(""));
        assertNull(InputParser.parseDate(null));
    }

    @Test
    public void wrongDatesGetSpecificMessages() {
        assertEquals("The year must be a number, like 2027", messageOf(() -> InputParser.parseDate("abcd-03-15")));
        assertEquals("The month must be a number, like 03", messageOf(() -> InputParser.parseDate("2027-March-15")));
        assertEquals("The month must be between 1 and 12", messageOf(() -> InputParser.parseDate("2027-13-15")));
        assertEquals("That month does not have a day 30", messageOf(() -> InputParser.parseDate("2027-02-30")));
        assertEquals("The year must be between 2000 and 2100", messageOf(() -> InputParser.parseDate("1850-01-01")));
        assertEquals("The year must be between 2000 and 2100", messageOf(() -> InputParser.parseDate("-5-01-01".substring(1))));
        assertEquals("Enter the date as year-month-day, like 2027-03-15", messageOf(() -> InputParser.parseDate("tomorrow")));
    }

    @Test
    public void timesAreRead() {
        assertEquals(LocalTime.of(9, 30), InputParser.parseTime("9:30"));
        assertNull(InputParser.parseTime(" "));
        for (String wrong : List.of("25:00", "nine", "10", "10:75")) {
            assertEquals("Enter the time as hours and minutes, like 09:30", messageOf(() -> InputParser.parseTime(wrong)));
        }
    }

    @Test
    public void effortMustBeAPositiveWholeNumber() {
        assertEquals(Integer.valueOf(4), InputParser.parseEffort("4"));
        assertNull(InputParser.parseEffort(""));
        assertEquals("Effort cannot be negative", messageOf(() -> InputParser.parseEffort("-3")));
        assertEquals("Effort must be a whole number of hours, like 4", messageOf(() -> InputParser.parseEffort("four")));
        assertEquals("Effort can be at most 1000 hours", messageOf(() -> InputParser.parseEffort("5000")));
    }

    @Test
    public void allProblemsAreReportedTogether() {
        Validator validator = new Validator();
        validator.required("  ", "title", "Title", 10);
        validator.email("nobody", "email");
        validator.password("short", "password");
        validator.dateOrder(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1), "end");
        try {
            validator.throwIfInvalid();
            fail();
        } catch (ValidationException problem) {
            assertEquals(List.of("title", "email", "password", "end"), List.copyOf(problem.getErrors().keySet()));
            assertEquals("Title cannot be empty", problem.getErrors().get("title"));
        }
    }

    @Test
    public void webAddressesAreCheckedAndCompleted() {
        assertEquals("https://example.com/a", new Validator().webAddress("example.com/a", "url", true));
        assertEquals("http://example.com", new Validator().webAddress("http://example.com", "url", true));
        assertEquals("https://example.com:8080/x", new Validator().webAddress("example.com:8080/x", "url", true));
        assertEquals("", new Validator().webAddress("", "url", false));
        for (String wrong : List.of("javascript:alert(1)", "file:///C:/secret.txt", "not a link", "ftp://example.com", "localhost")) {
            Validator validator = new Validator();
            validator.webAddress(wrong, "url", true);
            assertFalse(wrong, validator.isValid());
        }
    }

    @Test
    public void passwordsAreHashedWithTheirOwnSalt() {
        String hash = Passwords.hash("correct horse 1");
        assertNotEquals(hash, Passwords.hash("correct horse 1"));
        assertFalse(hash.contains("horse"));
        assertTrue(Passwords.matches("correct horse 1", hash));
        assertFalse(Passwords.matches("correct horse 2", hash));
    }

    @Test
    public void csvQuotesSpecialTextAndStopsFormulas() {
        String csv = Csv.write(List.of(List.of("Title", "Notes"), List.of("Say \"hi\", now", "=SUM(A1)")));
        assertTrue(csv, csv.contains("\"Say \"\"hi\"\", now\""));
        assertFalse("A spreadsheet would run this as a formula", csv.contains(",=SUM"));
    }

    @Test
    public void jsonIsEscaped() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("text", "line\n\"quoted\" \\ tab\t");
        value.put("empty", null);
        value.put("list", Arrays.asList(1, true, LocalDate.of(2027, 1, 2)));
        String json = Json.write(value).replaceAll("\\s+", "");
        assertEquals("{\"text\":\"line\\n\\\"quoted\\\"\\\\tab\\t\",\"empty\":null,\"list\":[1,true,\"2027-01-02\"]}", json);
    }
}
