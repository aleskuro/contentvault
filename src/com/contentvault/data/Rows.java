package com.contentvault.data;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.contentvault.model.BaseEntity;

/** Reads typed values from result rows. */
final class Rows {

    private Rows() {
    }

    static LocalDate date(ResultSet row, String column) throws SQLException {
        String text = row.getString(column);
        return text == null ? null : LocalDate.parse(text);
    }

    static LocalTime time(ResultSet row, String column) throws SQLException {
        String text = row.getString(column);
        return text == null ? null : LocalTime.parse(text);
    }

    static LocalDateTime dateTime(ResultSet row, String column) throws SQLException {
        String text = row.getString(column);
        return text == null ? null : LocalDateTime.parse(text);
    }

    static <E extends Enum<E>> E choice(ResultSet row, String column, Class<E> type) throws SQLException {
        String text = row.getString(column);
        return text == null ? null : Enum.valueOf(type, text);
    }

    static Integer integer(ResultSet row, String column) throws SQLException {
        int value = row.getInt(column);
        return row.wasNull() ? null : value;
    }

    /** Lists are stored as text with one entry per line. */
    static List<String> lines(ResultSet row, String column) throws SQLException {
        List<String> lines = new ArrayList<>();
        for (String line : row.getString(column).split("\n")) {
            if (!line.isBlank()) {
                lines.add(line);
            }
        }
        return lines;
    }

    static String joinLines(List<String> lines) {
        return String.join("\n", lines);
    }

    /** Fills in the ID and dates that every record has. */
    static <T extends BaseEntity> T identity(T entity, ResultSet row) throws SQLException {
        entity.setId(row.getInt("id"));
        entity.setCreatedAt(dateTime(row, "created_at"));
        entity.setUpdatedAt(dateTime(row, "updated_at"));
        return entity;
    }
}
