package com.contentvault.controller;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.contentvault.model.Attachment;
import com.contentvault.model.Idea;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.VaultItem;
import com.contentvault.util.ValidationException;

/** Manages the content library: written pieces, files and links. */
public class LibraryController extends Controller {

    private static final Set<String> IMAGES = Set.of(".png", ".jpg", ".jpeg", ".gif", ".bmp", ".webp", ".svg", ".tif", ".tiff", ".heic");
    private static final Set<String> VIDEOS = Set.of(".mp4", ".mov", ".avi", ".mkv", ".webm", ".wmv", ".m4v");
    private static final Set<String> SOUNDS = Set.of(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac", ".wma");
    private static final Set<String> PLAIN_TEXT = Set.of(".txt", ".md", ".csv", ".json", ".xml", ".srt", ".vtt", ".log");
    /** Java can draw these without extra libraries. */
    private static final Set<String> DRAWABLE = Set.of(".png", ".jpg", ".jpeg", ".gif", ".bmp");
    private static final int PREVIEW_BYTES = 100_000;

    LibraryController(AppContext app) {
        super(app);
    }

    /** Adds a written piece or a link. */
    public Resource create(Resource draft) {
        requireEditor();
        Resource resource = new Resource(draft);
        validate(resource);
        if (resource.getType().isText() && resource.getBody().isBlank()) {
            throw new ValidationException("body", "Write the " + resource.getType().getLabel().toLowerCase() + " first");
        }
        insert(resource, "created");
        return resource;
    }

    private void insert(Resource resource, String action) {
        inTransaction(() -> {
            app.getLibraryDao().insert(resource, workspaceId(), userId());
            if (resource.getFile() != null) {
                app.getLibraryDao().insertAttachment(resource.getFile(), workspaceId(), resource, null);
            }
            log(resource, action, "");
        });
        model().getResources().add(resource);
        model().fireChanged();
    }

    /**
     * Copies a file into the data folder. This part can take a while for a
     * large file, so screens run it in the background, then call {@link #addFile}.
     */
    public Attachment copyIn(Path source) throws IOException {
        return app.getFiles().store(source);
    }

    /** Adds a copied file to the library. If that fails, the copy is removed again. */
    public Resource addFile(Attachment file, ResourceType type) throws IOException {
        try {
            requireEditor();
            Resource resource = new Resource();
            resource.setType(type == null ? guessType(file) : type);
            resource.setTitle(titleOf(file));
            resource.setFile(file);
            validate(resource);
            insert(resource, "uploaded");
            return resource;
        } catch (RuntimeException problem) {
            app.getFiles().delete(file);
            throw problem;
        }
    }

    private static String titleOf(Attachment file) {
        String name = file.getFileName();
        String title = name.substring(0, name.length() - file.getExtension().length()).replace('_', ' ').trim();
        return title.isEmpty() ? name : title;
    }

    /** Works out the type from the file extension. */
    static ResourceType guessType(Attachment file) {
        String extension = file.getExtension();
        if (IMAGES.contains(extension)) {
            return file.getFileName().toLowerCase().matches(".*screen[ _-]?(shot|cap).*") ? ResourceType.SCREENSHOT : ResourceType.IMAGE;
        } else if (VIDEOS.contains(extension)) {
            return ResourceType.VIDEO;
        } else if (SOUNDS.contains(extension)) {
            return ResourceType.AUDIO;
        }
        return extension.equals(".pdf") ? ResourceType.PDF : ResourceType.DOCUMENT;
    }

    public void update(Resource resource, Consumer<Resource> edit) {
        change(List.of(resource), edit, null, "Changed \"" + resource.getTitle() + "\"");
    }

    public void autosave(Resource resource, Consumer<Resource> edit) {
        changeText(resource, edit);
    }

    /** Swaps the file but keeps the title, tags and links. */
    public void replaceFile(Resource resource, Attachment replacement) throws IOException {
        Attachment previous = resource.getFile();
        VaultItem before = resource.snapshot();
        try {
            requireEditor();
            inTransaction(() -> {
                if (previous != null) {
                    app.getLibraryDao().deleteAttachment(previous);
                }
                app.getLibraryDao().insertAttachment(replacement, workspaceId(), resource, null);
                resource.setFile(replacement);
                resource.touch();
                save(resource);
                log(resource, "updated", "Replaced the file with " + replacement.getFileName());
            }, () -> resource.restoreFrom(before));
        } catch (RuntimeException problem) {
            app.getFiles().delete(replacement);
            throw problem;
        }
        model().getUndoStack().clear(); // Older snapshots point at the file that is about to go.
        if (previous != null) {
            app.getFiles().delete(previous);
        }
        model().fireChanged();
    }

    public void setIdeas(Resource resource, List<Idea> chosen) {
        List<Idea> current = model().getIdeasUsing(resource);
        List<Idea> toChange = new ArrayList<>(chosen);
        toChange.addAll(current);
        toChange = toChange.stream().distinct().filter(idea -> current.contains(idea) != chosen.contains(idea)).toList();
        change(toChange, idea -> {
            if (!idea.getResources().remove(resource)) {
                idea.getResources().add(resource);
            }
        }, null, "Changed the ideas linked to \"" + resource.getTitle() + "\"");
    }

    // Reading files

    public Path getPath(Attachment file) {
        return app.getFiles().pathOf(file);
    }

    /** The name to suggest when saving a copy. Follows the title, so a renamed resource downloads under its new name. */
    public String getDownloadName(Resource resource) {
        String extension = resource.getFile() == null ? ".txt" : resource.getFile().getExtension();
        String title = resource.getTitle().replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        return title.toLowerCase().endsWith(extension) ? title : title + extension;
    }

    /** Saves a copy of a file, or a text file with what was written. */
    public void saveCopy(Resource resource, Path target) throws IOException {
        if (resource.getFile() != null) {
            app.getFiles().copyTo(resource.getFile(), target);
        } else {
            Files.writeString(target, resource.getType().isLink() ? resource.getUrl() : resource.getBody(), StandardCharsets.UTF_8);
        }
    }

    public static boolean isDrawable(Attachment file) {
        return DRAWABLE.contains(file.getExtension());
    }

    public static boolean isPlainText(Attachment file) {
        return PLAIN_TEXT.contains(file.getExtension());
    }

    /** The start of a text file, enough for a preview. */
    public String readStart(Attachment file) throws IOException {
        try (InputStream input = Files.newInputStream(getPath(file))) {
            return new String(input.readNBytes(PREVIEW_BYTES), StandardCharsets.UTF_8);
        }
    }
}
