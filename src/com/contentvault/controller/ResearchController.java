package com.contentvault.controller;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.contentvault.model.Attachment;
import com.contentvault.model.Idea;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.VaultItem;
import com.contentvault.util.Validator;

/** Manages the research vault: sources, findings and their files. */
public class ResearchController extends Controller {

    ResearchController(AppContext app) {
        super(app);
    }

    public ResearchRecord create(ResearchRecord draft) {
        requireEditor();
        ResearchRecord record = new ResearchRecord(draft);
        validate(record);
        inTransaction(() -> {
            app.getLibraryDao().insert(record, workspaceId(), userId());
            log(record, "created", "");
        });
        model().getResearch().add(record);
        model().fireChanged();
        return record;
    }

    public void update(ResearchRecord record, Consumer<ResearchRecord> edit) {
        change(List.of(record), edit, null, "Changed \"" + record.getTitle() + "\"");
    }

    public void autosave(ResearchRecord record, Consumer<ResearchRecord> edit) {
        changeText(record, edit);
    }

    /** Links the record to exactly these ideas. The change shows on both sides. */
    public void setIdeas(ResearchRecord record, List<Idea> chosen) {
        List<Idea> current = model().getIdeasUsing(record);
        List<Idea> toChange = new ArrayList<>(chosen);
        toChange.addAll(current);
        toChange = toChange.stream().distinct().filter(idea -> current.contains(idea) != chosen.contains(idea)).toList();
        change(toChange, idea -> {
            if (!idea.getResearch().remove(record)) {
                idea.getResearch().add(record);
            }
        }, null, "Changed the ideas linked to \"" + record.getTitle() + "\"");
    }

    /** Attaches a file that was already copied into the data folder. */
    public void attach(ResearchRecord record, Attachment file) throws IOException {
        VaultItem before = record.snapshot();
        try {
            requireEditor();
            inTransaction(() -> {
                app.getLibraryDao().insertAttachment(file, workspaceId(), null, record);
                record.touch();
                save(record);
                log(record, "updated", "Added file " + file.getFileName());
            }, () -> record.restoreFrom(before));
        } catch (RuntimeException problem) {
            app.getFiles().delete(file);
            throw problem;
        }
        record.getAttachments().add(file);
        model().getUndoStack().clear(); // Older snapshots do not list the new file.
        model().fireChanged();
    }

    /** Renames a file. Its extension stays, so it still opens in the right program. */
    public void renameFile(Attachment file, String name) {
        requireEditor();
        Validator validator = new Validator();
        String clean = validator.required(name, "name", "File name", 200);
        validator.check(!clean.matches(".*[<>:\"/\\\\|?*].*"), "name", "A file name cannot contain < > : \" / \\ | ? *");
        validator.throwIfInvalid();
        String before = file.getFileName();
        inTransaction(() -> {
            file.setFileName(clean.toLowerCase().endsWith(file.getExtension()) ? clean : clean + file.getExtension());
            file.touch();
            app.getLibraryDao().renameAttachment(file);
        }, () -> file.setFileName(before));
        model().fireChanged();
    }

    public void deleteFile(ResearchRecord record, Attachment file) throws IOException {
        requireEditor();
        inTransaction(() -> {
            app.getLibraryDao().deleteAttachment(file);
            log(record, "updated", "Removed file " + file.getFileName());
        });
        record.getAttachments().remove(file);
        model().getUndoStack().clear(); // Older snapshots still list the deleted file.
        app.getFiles().delete(file);
        model().fireChanged();
    }

    public void saveCopy(Attachment file, Path target) throws IOException {
        app.getFiles().copyTo(file, target);
    }
}
