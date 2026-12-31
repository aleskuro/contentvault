package com.contentvault.util;

import java.util.Iterator;
import java.util.Map;

/** Writes maps, lists, text, numbers and booleans as indented JSON. */
public final class Json {

    private Json() {
    }

    public static String write(Object value) {
        StringBuilder text = new StringBuilder();
        append(text, value, 0);
        return text.append('\n').toString();
    }

    private static void append(StringBuilder text, Object value, int depth) {
        if (value == null || value instanceof Number || value instanceof Boolean) {
            text.append(value);
        } else if (value instanceof Map<?, ?> map) {
            appendMap(text, map, depth);
        } else if (value instanceof Iterable<?> list) {
            appendList(text, list, depth);
        } else {
            appendText(text, value.toString());
        }
    }

    private static void appendMap(StringBuilder text, Map<?, ?> map, int depth) {
        if (map.isEmpty()) {
            text.append("{}");
            return;
        }
        text.append('{');
        Iterator<? extends Map.Entry<?, ?>> entries = map.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<?, ?> entry = entries.next();
            newLine(text, depth + 1);
            appendText(text, String.valueOf(entry.getKey()));
            text.append(": ");
            append(text, entry.getValue(), depth + 1);
            if (entries.hasNext()) {
                text.append(',');
            }
        }
        newLine(text, depth);
        text.append('}');
    }

    private static void appendList(StringBuilder text, Iterable<?> list, int depth) {
        Iterator<?> items = list.iterator();
        if (!items.hasNext()) {
            text.append("[]");
            return;
        }
        text.append('[');
        while (items.hasNext()) {
            newLine(text, depth + 1);
            append(text, items.next(), depth + 1);
            if (items.hasNext()) {
                text.append(',');
            }
        }
        newLine(text, depth);
        text.append(']');
    }

    private static void appendText(StringBuilder text, String value) {
        text.append('"');
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> text.append("\\\"");
                case '\\' -> text.append("\\\\");
                case '\n' -> text.append("\\n");
                case '\r' -> text.append("\\r");
                case '\t' -> text.append("\\t");
                default -> {
                    if (c < 0x20) {
                        text.append(String.format("\\u%04x", (int) c));
                    } else {
                        text.append(c);
                    }
                }
            }
        }
        text.append('"');
    }

    private static void newLine(StringBuilder text, int depth) {
        text.append('\n').append("  ".repeat(depth));
    }
}
