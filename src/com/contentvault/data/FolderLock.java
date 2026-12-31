package com.contentvault.data;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Keeps a second copy of the program out of a data folder that is in use. Each
 * copy holds the data in memory, so two of them would overwrite each other's
 * changes. The system releases the lock by itself if the program crashes.
 */
class FolderLock implements AutoCloseable {

    private final FileChannel channel;

    /** @throws IOException when the folder is in use, with a message that can be shown */
    FolderLock(Path file) throws IOException {
        channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        if (!lock()) {
            channel.close();
            throw new IOException("Content Vault is already open. Use that window, or close it and start again.");
        }
    }

    private boolean lock() throws IOException {
        try {
            return channel.tryLock() != null;
        } catch (OverlappingFileLockException sameProgram) {
            return false;
        }
    }

    @Override
    public void close() throws IOException {
        channel.close(); // Also releases the lock.
    }
}
