package com.contentvault.view.library;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.controller.LibraryController;
import com.contentvault.model.Attachment;
import com.contentvault.model.Idea;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.ResearchType;
import com.contentvault.model.Tag;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Autosave;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FileDialogs;
import com.contentvault.view.component.Form;
import com.contentvault.view.component.ListEditor;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.ParsedField;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.idea.IdeaFields;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** The page of one research record. Changes save by themselves. */
public class ResearchPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int PREVIEW_HEIGHT = 260;

    private final transient MainFrame window;
    private final transient ResearchRecord record;
    private final transient Autosave autosave = new Autosave(() -> { });
    private final boolean canEdit;
    private final ChoiceField<ResearchType> type = ChoiceField.of(ResearchType.class, "Type", false);
    private final ParsedField<LocalDate> publishedOn = ParsedField.date();
    private final MultiField<Tag> tags;
    private final MultiField<Idea> ideas;
    private final JPanel files = Panels.column(2);

    public ResearchPanel(MainFrame window, ResearchRecord record) {
        super(new ColumnLayout(18));
        this.window = window;
        this.record = record;
        canEdit = window.canEdit();
        setOpaque(false);
        Panels.pad(this, 20, 28, 36, 28);

        TextBox title = TextBox.title(19);
        bind(title, record::getTitle, ResearchRecord::setTitle, true);
        TextBox description = new TextBox("What is it about?", 3);
        bind(description, record::getDescription, ResearchRecord::setDescription, false);
        TextBox notes = new TextBox("Your own thoughts about it", 6);
        bind(notes, record::getNotes, ResearchRecord::setNotes, false);
        JTextField source = Fields.text("Author, site or publisher");
        source.setEditable(canEdit);
        autosave.bind(source, record::getSource, text -> save(r -> r.setSource(text)), false);
        ListEditor findings = new ListEditor("One finding per line", "Add a finding");
        autosave.bind(findings, record::getKeyFindings, lines -> save(r -> r.setKeyFindings(lines)));

        type.onChange(value -> update(r -> r.setType(value)));
        publishedOn.onChange(value -> window.getApp().research().update(record, r -> r.setPublishedOn(value)));
        tags = IdeaFields.tags(window).framed();
        tags.onChange(values -> update(r -> r.setTags(values)));
        ideas = IdeaLinks.create(window, values -> window.run(() -> window.getApp().research().setIdeas(record, values))).framed();

        JPanel heading = Panels.with(new RowLayout(4, true));
        heading.add(Panels.pad(title, 3, 0, 0, 0), RowLayout.GROW);
        if (canEdit) {
            heading.add(createArchiveButton());
            heading.add(Buttons.icon("trash-2", "Move to the trash", this::trash));
        }
        add(heading);
        add(new Form()
                .addPair("type", "Type", type, "source", "Source", source)
                .addPair("url", "Web address", createUrlRow(), "publishedOn", "Published on", publishedOn)
                .add("description", "Description", description)
                .add("findings", "Key findings", findings)
                .add("notes", "Notes", notes)
                .addPair("tags", "Tags", tags, "ideas", "Used in ideas", ideas));
        JButton attach = Buttons.secondary("Attach files", "paperclip", () -> attach(FileDialogs.chooseFiles(window, true)));
        attach.setVisible(canEdit);
        add(Panels.column(8, Panels.sides(Texts.field("Attachments"), attach), files));
        if (canEdit) {
            Uploads.acceptDrops(this, this::attach);
        }
        IdeaFields.setEnabled(canEdit, type, publishedOn, findings, tags, ideas);
    }

    private JPanel createUrlRow() {
        JTextField url = Fields.text("https://");
        url.setEditable(canEdit);
        autosave.bindWhenDone(url, record::getUrl, text -> save(r -> r.setUrl(text)), false);
        JPanel row = Panels.with(new RowLayout(4));
        row.add(url, RowLayout.GROW);
        row.add(Buttons.icon("external-link", "Open in the browser", () -> {
            autosave.flush();
            if (record.getUrl().isBlank()) {
                window.toast("Enter a web address first");
            } else {
                window.runWithFiles(() -> FileDialogs.openWebsite(record.getUrl()));
            }
        }));
        return row;
    }

    private JButton createArchiveButton() {
        boolean archived = record.isArchived();
        return Buttons.icon(archived ? "archive-restore" : "archive", archived ? "Take out of the archive" : "Archive", () -> {
            autosave.flush();
            window.runWithUndo(archived ? "Back in the Research Vault" : "Moved to the archive", () -> {
                if (archived) {
                    window.getApp().trash().unarchive(List.of(record));
                } else {
                    window.getApp().trash().archive(List.of(record));
                }
            });
        });
    }

    private void trash() {
        flush(); // In the trash it can no longer change.
        window.runWithUndo("Moved to the trash", () -> window.getApp().trash().moveToTrash(List.of(record)));
    }

    private void bind(TextBox box, java.util.function.Supplier<String> read, java.util.function.BiConsumer<ResearchRecord, String> write, boolean required) {
        box.getArea().setEditable(canEdit);
        autosave.bind(box.getArea(), read, text -> save(r -> write.accept(r, text)), required);
    }

    private boolean save(java.util.function.Consumer<ResearchRecord> edit) {
        return window.run(() -> window.getApp().research().autosave(record, edit));
    }

    private void update(java.util.function.Consumer<ResearchRecord> edit) {
        window.run(() -> window.getApp().research().update(record, edit));
    }

    public ResearchRecord getRecord() { return record; }

    public void flush() {
        if (publishedOn.getField().isFocusOwner()) {
            publishedOn.commit();
        }
        autosave.flush();
    }

    public void refresh() {
        autosave.refresh();
        type.setValue(record.getType());
        publishedOn.setValue(record.getPublishedOn());
        tags.setValues(record.getTags());
        ideas.setValues(VaultModel.withoutTrashed(window.getApp().getModel().getIdeasUsing(record)));
        showFiles();
    }

    // Attachments

    private void attach(List<Path> paths) {
        Uploads.copy(window, paths, copied -> window.runWithFiles(() -> {
            for (Attachment file : copied) {
                window.getApp().research().attach(record, file);
            }
        }));
    }

    private void showFiles() {
        files.removeAll();
        if (record.getAttachments().isEmpty()) {
            files.add(Texts.muted("No files yet."));
        }
        for (Attachment file : record.getAttachments()) {
            files.add(createFileRow(file));
            if (LibraryController.isDrawable(file)) {
                files.add(Panels.pad(Panels.column(0, new ImageView(window.getApp().library().getPath(file), PREVIEW_HEIGHT, false)), 2, 0, 10, 0));
            }
        }
    }

    private VaultRow createFileRow(Attachment file) {
        VaultRow row = new VaultRow("Open " + file.getFileName(),
                () -> window.runWithFiles(() -> FileDialogs.openFile(window.getApp().library().getPath(file))));
        Panels.pad(row, 5, 6, 5, 4);
        row.add(new JLabel(Icons.get("paperclip", 14, Theme.color("muted"))));
        row.add(Texts.body(file.getFileName()), RowLayout.GROW);
        row.add(Texts.muted(ResourceText.size(file.getSizeBytes()) + "  ·  " + Dates.day(file.getCreatedAt().toLocalDate())));
        JPanel actions = Panels.row(0, Buttons.icon("download", "Save a copy of " + file.getFileName(), () -> download(file)));
        if (canEdit) {
            actions.add(Buttons.icon("pencil", "Rename " + file.getFileName(), () -> Dialogs.ask(window, "Rename file", "File name",
                    file.getFileName(), "Rename", name -> window.getApp().research().renameFile(file, name))));
            actions.add(Buttons.icon("x", "Delete " + file.getFileName(), () -> {
                if (Dialogs.confirm(window, "Delete this file?", "\"" + file.getFileName() + "\" will be deleted. This cannot be undone.", "Delete file")) {
                    window.runWithFiles(() -> window.getApp().research().deleteFile(record, file));
                }
            }));
        }
        row.add(actions);
        return row;
    }

    private void download(Attachment file) {
        Path target = FileDialogs.chooseTarget(window, file.getFileName());
        if (target != null) {
            window.runWithFiles(() -> {
                window.getApp().research().saveCopy(file, target);
                window.toast("Saved as " + target.getFileName());
            });
        }
    }
}
