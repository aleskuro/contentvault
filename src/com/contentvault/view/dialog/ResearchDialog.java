package com.contentvault.view.dialog;

import javax.swing.JTextField;

import com.contentvault.model.ResearchRecord;
import com.contentvault.model.ResearchType;
import com.contentvault.model.Tag;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.idea.IdeaFields;

/** The form for a new research record. Notes, findings and files are added on its page. */
public class ResearchDialog {

    private final FormDialog dialog;
    private ResearchRecord created;

    public ResearchDialog(MainFrame window) {
        JTextField title = Fields.text("What did you find?");
        ChoiceField<ResearchType> type = ChoiceField.of(ResearchType.class, "Type", false);
        type.setValue(ResearchType.ARTICLE);
        JTextField source = Fields.text("Author, site or publisher");
        JTextField url = Fields.text("https://");
        TextBox description = new TextBox("What is it about?", 3);
        MultiField<Tag> tags = IdeaFields.tags(window).framed();
        dialog = new FormDialog(window, "New research", 500, "Create record", () -> {
            ResearchRecord draft = new ResearchRecord();
            draft.setTitle(title.getText());
            draft.setType(type.getValue());
            draft.setSource(source.getText());
            draft.setUrl(url.getText());
            draft.setDescription(description.getText());
            draft.setTags(tags.getValues());
            created = window.getApp().research().create(draft);
        });
        dialog.getForm()
                .add("title", "Title", title)
                .addPair("type", "Type", type, "source", "Source", source)
                .add("url", "Web address", url)
                .add("description", "Description", description)
                .add("tags", "Tags", tags);
    }

    public FormDialog getDialog() { return dialog; }

    /** The record that was saved, or null. */
    public ResearchRecord getCreated() { return created; }

    public boolean open() {
        return dialog.open();
    }
}
