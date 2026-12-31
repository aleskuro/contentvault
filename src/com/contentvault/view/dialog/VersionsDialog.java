package com.contentvault.view.dialog;

import java.util.List;

import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.model.ContentDraft;
import com.contentvault.model.DraftField;
import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.theme.Theme;

/** Saved versions of one text, such as the script. Save the current text, or bring an older one back. */
public class VersionsDialog extends FormDialog {

    private static final long serialVersionUID = 1L;
    private static final int PREVIEW_LINES = 5;

    private final transient MainFrame main;
    private final transient Idea idea;
    private final DraftField field;
    private final JTextField name = Fields.text("Name (optional), for example: Shorter ending");
    private final JPanel versions = Panels.column(8);

    public VersionsDialog(MainFrame window, Idea idea, DraftField field) {
        super(window, "Versions of the " + field.getLabel().toLowerCase(), 540, "Done", () -> { });
        this.main = window;
        this.idea = idea;
        this.field = field;
        JPanel save = Panels.with(new RowLayout(8));
        save.add(name, RowLayout.GROW);
        save.add(Buttons.secondary("Save current text", "save", this::saveCurrent));
        name.addActionListener(event -> saveCurrent());
        if (window.canEdit()) {
            getForm().addFull(save);
        }
        getForm().addFull(versions);
        showVersions();
        withoutCancel();
    }

    private void showVersions() {
        List<ContentDraft> drafts = main.getApp().ideas().getDrafts(idea).stream().filter(draft -> draft.getField() == field).toList();
        versions.removeAll();
        if (drafts.isEmpty()) {
            versions.add(Panels.pad(Texts.muted("No versions yet. Save one before a big rewrite, so you can go back."), 10, 0, 10, 0));
        }
        for (ContentDraft draft : drafts) {
            versions.add(createCard(draft));
        }
    }

    private Card createCard(ContentDraft draft) {
        JPanel heading = Panels.with(new RowLayout(4));
        String label = draft.getLabel().isBlank() ? "Version" : draft.getLabel();
        heading.add(Panels.row(8, Texts.strong(label), Texts.muted(Dates.exact(draft.getCreatedAt()))), RowLayout.GROW);
        if (main.canEdit()) {
            if (!draft.getBody().equals(idea.getDraftText(field))) {
                heading.add(Buttons.quiet("Restore", "rotate-ccw", () -> restore(draft)));
            } else {
                heading.add(Texts.muted("Current text"));
            }
            heading.add(Buttons.icon("trash-2", "Delete this version", () -> delete(draft)));
        }
        Card card = new Card(new ColumnLayout(6), heading,
                new WrappedText(draft.getBody(), Theme.font(Theme.BODY), Theme.color("secondary"), PREVIEW_LINES));
        return Panels.pad(card, 8, 14, 12, 8);
    }

    private void saveCurrent() {
        if (main.run(() -> main.getApp().ideas().saveDraft(idea, field, name.getText()))) {
            name.setText("");
            changed();
        }
    }

    private void restore(ContentDraft draft) {
        if (main.runWithUndo("Version restored", () -> main.getApp().ideas().restoreDraft(idea, draft))) {
            dispose();
        }
    }

    private void delete(ContentDraft draft) {
        if (Dialogs.confirm(this, "Delete this version?", "It cannot be brought back. The current text stays as it is.", "Delete")
                && main.run(() -> main.getApp().ideas().deleteDraft(draft))) {
            changed();
        }
    }

    private void changed() {
        showVersions();
        resizeToFit();
        repaint();
    }
}
