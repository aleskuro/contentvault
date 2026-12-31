package com.contentvault.view.library;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.controller.LibraryController;
import com.contentvault.model.Idea;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.Tag;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Autosave;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FileDialogs;
import com.contentvault.view.component.Form;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.idea.IdeaFields;
import com.contentvault.view.theme.Theme;

/** Everything about one library item: a preview, its details, its ideas and what can be done with it. */
class ResourcePanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int PREVIEW_HEIGHT = 230;

    private final transient MainFrame window;
    private final transient Resource resource;
    private final transient Autosave autosave = new Autosave(() -> { });
    private final ChoiceField<ResourceType> type;
    private final MultiField<Tag> tags;
    private final MultiField<Idea> ideas;
    private final boolean canEdit;

    ResourcePanel(MainFrame window, Resource resource, Runnable close) {
        super(new ColumnLayout(16));
        this.window = window;
        this.resource = resource;
        canEdit = window.canEdit();
        setOpaque(false);
        Panels.pad(this, 14, 18, 28, 18);

        // Only types that hold the same kind of content, because a file cannot become a hook.
        type = new ChoiceField<>(() -> Arrays.stream(ResourceType.values()).filter(option -> option.isFile() == resource.getType().isFile()
                && option.isText() == resource.getType().isText()).toList(), ResourceType::getLabel, ChoiceField::iconOf, "Type", false);
        type.onChange(value -> update(r -> r.setType(value)));
        tags = IdeaFields.tags(window).framed();
        tags.onChange(values -> update(r -> r.setTags(values)));
        ideas = IdeaLinks.create(window, values -> window.run(() -> window.getApp().library().setIdeas(resource, values))).framed();

        JPanel heading = Panels.with(new RowLayout(4, true));
        TextBox title = TextBox.title(16);
        connect(title, resource::getTitle, Resource::setTitle, true);
        heading.add(Panels.pad(title, 4, 0, 0, 0), RowLayout.GROW);
        heading.add(Buttons.icon("x", "Close (Esc)", close));
        add(heading);
        addContent();

        TextBox description = new TextBox("What is it good for?", 2);
        connect(description, resource::getDescription, Resource::setDescription, false);
        add(new Form().add("type", "Type", type).add("description", "Description", description)
                .add("tags", "Tags", tags).add("ideas", "Used in ideas", ideas));
        add(Texts.muted("Added " + Dates.exact(resource.getCreatedAt())));
        add(createActions());
        IdeaFields.setEnabled(canEdit, type, tags, ideas);
    }

    private void addContent() {
        if (resource.getType().isText()) {
            TextBox body = new TextBox("Write or paste the text", 8);
            connect(body, resource::getBody, Resource::setBody, false);
            add(body);
        } else if (resource.getType().isLink()) {
            JTextField url = Fields.text("https://");
            url.setEditable(canEdit);
            autosave.bindWhenDone(url, resource::getUrl, text -> save(r -> r.setUrl(text)), true);
            JPanel row = Panels.with(new RowLayout(6));
            row.add(url, RowLayout.GROW);
            row.add(Buttons.secondary("Open", "external-link", () -> {
                autosave.flush();
                window.runWithFiles(() -> FileDialogs.openWebsite(resource.getUrl()));
            }));
            add(row);
        }
        if (resource.getFile() != null) {
            add(createFilePreview());
            add(WrappedText.muted(resource.getFile().getFileName() + "  ·  " + ResourceText.size(resource.getFile().getSizeBytes())));
        }
    }

    private JComponent createFilePreview() {
        Path file = window.getApp().library().getPath(resource.getFile());
        if (LibraryController.isDrawable(resource.getFile())) {
            return new ImageView(file, PREVIEW_HEIGHT, false);
        }
        Card card = new Card(new ColumnLayout(10));
        card.colors(Theme.color("well"), Theme.color("well"));
        if (LibraryController.isPlainText(resource.getFile())) {
            String text;
            try {
                text = window.getApp().library().readStart(resource.getFile());
            } catch (IOException problem) {
                text = "The file could not be read: " + problem.getMessage();
            }
            card.add(new WrappedText(text.isBlank() ? "The file is empty." : text, Theme.font(Theme.SMALL), Theme.color("secondary"), 14));
        } else {
            card.add(WrappedText.muted("Files of this type open in their own program."));
            card.add(Panels.wrap(0, Buttons.secondary("Open file", "external-link", this::openFile)));
        }
        return card;
    }

    private JPanel createActions() {
        JPanel actions = Panels.wrap(6);
        if (resource.getFile() != null) {
            actions.add(Buttons.secondary("Open", "external-link", this::openFile));
        } else if (resource.getType().isText()) {
            actions.add(Buttons.secondary("Copy text", "copy", () -> {
                autosave.flush();
                java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(resource.getBody()), null);
                window.toast("Text copied");
            }));
        }
        if (!resource.getType().isLink()) {
            actions.add(Buttons.secondary("Download", "download", this::download));
        }
        if (canEdit) {
            if (resource.getFile() != null) {
                actions.add(Buttons.secondary("Replace file", "refresh-cw", this::replace));
            }
            boolean archived = resource.isArchived();
            actions.add(Buttons.secondary(archived ? "Take out of the archive" : "Archive", archived ? "archive-restore" : "archive", () -> {
                autosave.flush();
                List<Resource> items = List.of(resource);
                window.runWithUndo(archived ? "Back in the library" : "Moved to the archive", () -> {
                    if (archived) {
                        window.getApp().trash().unarchive(items);
                    } else {
                        window.getApp().trash().archive(items);
                    }
                });
            }));
            actions.add(Buttons.secondary("Trash", "trash-2", this::trash));
        }
        return actions;
    }

    private void connect(TextBox box, java.util.function.Supplier<String> read, java.util.function.BiConsumer<Resource, String> write, boolean required) {
        box.getArea().setEditable(canEdit);
        autosave.bind(box.getArea(), read, text -> save(r -> write.accept(r, text)), required);
    }

    private boolean save(java.util.function.Consumer<Resource> edit) {
        return window.run(() -> window.getApp().library().autosave(resource, edit));
    }

    private void update(java.util.function.Consumer<Resource> edit) {
        window.run(() -> window.getApp().library().update(resource, edit));
    }

    private void openFile() {
        window.runWithFiles(() -> FileDialogs.openFile(window.getApp().library().getPath(resource.getFile())));
    }

    private void download() {
        autosave.flush();
        Path target = FileDialogs.chooseTarget(window, window.getApp().library().getDownloadName(resource));
        if (target != null) {
            window.runWithFiles(() -> {
                window.getApp().library().saveCopy(resource, target);
                window.toast("Saved as " + target.getFileName());
            });
        }
    }

    private void replace() {
        Uploads.copy(window, FileDialogs.chooseFiles(window, false), files -> window.runWithFiles(() -> {
            window.getApp().library().replaceFile(resource, files.get(0));
            window.toast("File replaced");
        }));
    }

    private void trash() {
        flush(); // In the trash it can no longer change.
        long used = VaultModel.withoutTrashed(window.getApp().getModel().getIdeasUsing(resource)).size();
        window.runWithUndo(used == 0 ? "Moved to the trash" : "Moved to the trash. It was used in " + (used == 1 ? "1 idea." : used + " ideas."),
                () -> window.getApp().trash().moveToTrash(List.of(resource)));
    }

    Resource getResource() { return resource; }

    void refresh() {
        autosave.refresh();
        type.setValue(resource.getType());
        tags.setValues(resource.getTags());
        ideas.setValues(VaultModel.withoutTrashed(window.getApp().getModel().getIdeasUsing(resource)));
    }

    void flush() { autosave.flush(); }
}
