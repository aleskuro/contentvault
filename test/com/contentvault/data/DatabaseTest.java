package com.contentvault.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Opening the data file, and saving several changes as one. */
public class DatabaseTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private Path file;

    @Before
    public void chooseFile() {
        file = folder.getRoot().toPath().resolve("vault").resolve("vault.db");
    }

    private String problemWhenOpening() {
        try (Database database = new Database(file)) {
            return "It opened " + database;
        } catch (DataAccessException problem) {
            return problem.getMessage();
        }
    }

    private static int countSettings(Database database) {
        return database.queryOne("SELECT COUNT(*) FROM settings", row -> row.getInt(1));
    }

    private static void addSetting(Database database, String name) {
        database.update("INSERT INTO settings (name, value) VALUES (?, ?)", name, "value");
    }

    @Test
    public void onlyOneCopyOfTheProgramCanUseAFolder() {
        try (Database first = new Database(file)) {
            assertTrue(problemWhenOpening().startsWith("Content Vault is already open"));
            addSetting(first, "still works");
        }
        try (Database second = new Database(file)) {
            assertEquals(1, countSettings(second));
        }
    }

    @Test
    public void aDamagedFileIsReportedAndLeftAlone() throws IOException {
        Files.createDirectories(file.getParent());
        String text = "This is not a database. ".repeat(100);
        Files.writeString(file, text);
        assertTrue(problemWhenOpening().startsWith("The data file is damaged or cannot be read"));
        assertTrue("The folder is free again", problemWhenOpening().startsWith("The data file is damaged"));
        assertEquals(text, Files.readString(file));
    }

    @Test
    public void dataFromANewerVersionIsNotTouched() {
        try (Database database = new Database(file)) {
            database.update("PRAGMA user_version = 99");
        }
        assertEquals("This data was saved by a newer version of Content Vault", problemWhenOpening());
    }

    @Test
    public void aTransactionSavesEverythingOrNothing() {
        try (Database database = new Database(file)) {
            List<String> told = new ArrayList<>();
            try {
                database.inTransaction(() -> {
                    addSetting(database, "outer");
                    database.inTransaction(() -> addSetting(database, "inner"));
                    database.afterCommit(() -> told.add("saved"));
                    addSetting(database, "outer"); // The name is already used.
                });
                fail("Expected a problem");
            } catch (DataAccessException problem) {
                assertEquals("Your change could not be saved", problem.getMessage());
            }
            assertEquals(0, countSettings(database));
            assertEquals(List.of(), told);

            database.inTransaction(() -> {
                database.inTransaction(() -> database.afterCommit(() -> told.add("saved " + countSettings(database))));
                addSetting(database, "later");
                assertEquals("Not before the outer transaction is done", List.of(), told);
            });
            assertEquals(List.of("saved 1"), told);
        }
    }
}
