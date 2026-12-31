package com.contentvault.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import com.contentvault.model.Attachment;

/** Keeps uploaded files in the data folder under generated names. */
public class FileStore {

    private final Path folder;

    public FileStore(Path folder) {
        this.folder = folder;
    }

    /** Copies a file into the store and returns its details. The original is not touched. */
    public Attachment store(Path source) throws IOException {
        if (!Files.isRegularFile(source)) {
            throw new IOException("\"" + source.getFileName() + "\" is not a file");
        }
        long size = Files.size(source);
        if (size == 0) {
            throw new IOException("\"" + source.getFileName() + "\" is empty");
        }
        Files.createDirectories(folder);
        Attachment file = new Attachment();
        file.setFileName(source.getFileName().toString());
        file.setStoredName(UUID.randomUUID() + file.getExtension());
        file.setSizeBytes(size);
        Files.copy(source, pathOf(file));
        return file;
    }

    public Path pathOf(Attachment file) {
        return folder.resolve(file.getStoredName());
    }

    /** Saves a copy somewhere else, replacing a file that is already there. */
    public void copyTo(Attachment file, Path target) throws IOException {
        Files.copy(pathOf(file), target, StandardCopyOption.REPLACE_EXISTING);
    }

    public void delete(Attachment file) throws IOException {
        Files.deleteIfExists(pathOf(file));
    }
}
