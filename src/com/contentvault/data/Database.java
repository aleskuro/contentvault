package com.contentvault.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.sqlite.SQLiteConfig;

/**
 * The connection to the SQLite file, with short methods for running SQL. The
 * tables are created from schema.sql the first time a file is opened.
 */
public class Database implements AutoCloseable {

    /** Turns one result row into an object. */
    @FunctionalInterface
    public interface RowReader<T> {
        T read(ResultSet row) throws SQLException;
    }

    private static final int SCHEMA_VERSION = 1;

    private final FolderLock lock;
    private final Connection connection;
    /** How many inTransaction calls are open. Only the outermost one commits. */
    private int transactionDepth;
    private final List<Runnable> afterCommit = new ArrayList<>();

    public Database(Path file) {
        lock = lock(file);
        connection = connect(file);
        try {
            createTables();
        } catch (RuntimeException | IOException problem) {
            close();
            throw problem instanceof IOException ? new DataAccessException(problem.getMessage(), problem) : cannotOpen(file, problem);
        }
    }

    private Connection connect(Path file) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setSynchronous(SQLiteConfig.SynchronousMode.NORMAL);
        config.setBusyTimeout(5000);
        try {
            return DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath(), config.toProperties());
        } catch (SQLException problem) {
            release();
            throw cannotOpen(file, problem);
        }
    }

    private static DataAccessException cannotOpen(Path file, Exception problem) {
        return new DataAccessException("The data file is damaged or cannot be read: " + file, problem);
    }

    private static FolderLock lock(Path file) {
        try {
            Path folder = Files.createDirectories(file.toAbsolutePath().getParent());
            return new FolderLock(folder.resolve("vault.lock"));
        } catch (IOException problem) {
            throw new DataAccessException(problem.getMessage(), problem);
        }
    }

    private void release() {
        try {
            lock.close();
        } catch (IOException problem) {
            throw new DataAccessException("The data folder could not be released", problem);
        }
    }

    private void createTables() throws IOException {
        int version = queryOne("PRAGMA user_version", row -> row.getInt(1));
        if (version > SCHEMA_VERSION) {
            throw new IOException("This data was saved by a newer version of Content Vault");
        }
        if (version == SCHEMA_VERSION) {
            return;
        }
        String script;
        try (InputStream file = Database.class.getResourceAsStream("schema.sql")) {
            script = new String(file.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?m)--.*$", "");
        }
        inTransaction(() -> {
            for (String statement : script.split(";")) {
                if (!statement.isBlank()) {
                    execute(statement);
                }
            }
            execute("PRAGMA user_version = " + SCHEMA_VERSION);
        });
    }

    private void execute(String sql) {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException problem) {
            throw new DataAccessException("The database rejected a command", problem);
        }
    }

    public <T> List<T> query(String sql, RowReader<T> reader, Object... values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            List<T> rows = new ArrayList<>();
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(reader.read(result));
                }
            }
            return rows;
        } catch (SQLException problem) {
            throw new DataAccessException("Saved data could not be read", problem);
        }
    }

    /** Returns the first row, or null when there is none. */
    public <T> T queryOne(String sql, RowReader<T> reader, Object... values) {
        List<T> rows = query(sql, reader, values);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** Runs a change and returns how many rows it affected. */
    public int update(String sql, Object... values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            return statement.executeUpdate();
        } catch (SQLException problem) {
            throw new DataAccessException("Your change could not be saved", problem);
        }
    }

    /** Inserts one row and returns its new ID. */
    public int insert(String table, String[] columns, Object... values) {
        String marks = String.join(", ", Collections.nCopies(columns.length, "?"));
        String sql = "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES (" + marks + ")";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, values);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        } catch (SQLException problem) {
            throw new DataAccessException("Your change could not be saved", problem);
        }
    }

    /** Updates the given columns of the row with this ID. */
    public void updateById(String table, String[] columns, int id, Object... values) {
        String sql = "UPDATE " + table + " SET " + String.join(" = ?, ", columns) + " = ? WHERE id = ?";
        Object[] all = java.util.Arrays.copyOf(values, values.length + 1);
        all[values.length] = id;
        update(sql, all);
    }

    public void deleteById(String table, int id) {
        update("DELETE FROM " + table + " WHERE id = ?", id);
    }

    /** Dates, times and enums are stored as text and booleans as 0 or 1. */
    private static void bind(PreparedStatement statement, Object[] values) throws SQLException {
        for (int i = 0; i < values.length; i++) {
            Object value = values[i];
            if (value instanceof Enum<?> choice) {
                value = choice.name();
            } else if (value instanceof Boolean flag) {
                value = flag ? 1 : 0;
            } else if (value != null && !(value instanceof Number)) {
                value = value.toString();
            }
            statement.setObject(i + 1, value);
        }
    }

    /**
     * Runs work so that either all of its changes are saved or none are. Calls
     * can be nested, in which case they join the outer transaction.
     */
    public void inTransaction(Runnable work) {
        if (transactionDepth > 0) {
            work.run();
            return;
        }
        try {
            connection.setAutoCommit(false);
            transactionDepth++;
            try {
                work.run();
                connection.commit();
            } catch (RuntimeException | SQLException problem) {
                afterCommit.clear();
                connection.rollback();
                throw problem;
            } finally {
                transactionDepth--;
                connection.setAutoCommit(true);
            }
        } catch (SQLException problem) {
            throw new DataAccessException("Your change could not be saved", problem);
        }
        List<Runnable> actions = List.copyOf(afterCommit);
        afterCommit.clear();
        actions.forEach(Runnable::run);
    }

    /**
     * Runs something once the open transaction is saved, or right away when
     * there is none. It never runs if saving fails.
     */
    public void afterCommit(Runnable action) {
        if (transactionDepth == 0) {
            action.run();
        } else {
            afterCommit.add(action);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException problem) {
            throw new DataAccessException("The data file could not be closed", problem);
        } finally {
            release();
        }
    }
}
