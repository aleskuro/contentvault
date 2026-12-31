package com.contentvault.util;

import java.util.ArrayList;
import java.util.List;

/** Writes rows in the CSV format that Excel and Google Sheets read. */
public final class Csv {

    private Csv() {
    }

    /** Starts with a byte order mark so Excel shows accented letters correctly. */
    public static String write(List<List<String>> rows) {
        StringBuilder text = new StringBuilder("\uFEFF");
        for (List<String> row : rows) {
            List<String> cells = new ArrayList<>();
            for (String value : row) {
                cells.add(cell(value));
            }
            text.append(String.join(",", cells)).append("\r\n");
        }
        return text.toString();
    }

    private static String cell(String value) {
        String text = value == null ? "" : value;
        if (!text.isEmpty() && "=+-@\t".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text; // Stops a spreadsheet from running the text as a formula.
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return '"' + text.replace("\"", "\"\"") + '"';
        }
        return text;
    }
}
