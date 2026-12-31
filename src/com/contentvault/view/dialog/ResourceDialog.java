package com.contentvault.view.dialog;

import java.util.Arrays;

import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.Tag;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.idea.IdeaFields;

/** The form for library items that are not files: texts such as hooks and scripts, and links. */
public class ResourceDialog {

    private final FormDialog dialog;
    private Resource created;

    public ResourceDialog(MainFrame window) {
        JTextField title = Fields.text("Name it so you can find it later");
        ChoiceField<ResourceType> type = new ChoiceField<>(
                () -> Arrays.stream(ResourceType.values()).filter(option -> !option.isFile()).toList(),
                ResourceType::getLabel, ChoiceField::iconOf, "Type", false);
        type.setValue(ResourceType.HOOK);
        TextBox body = new TextBox("Write or paste the text", 7);
        JTextField url = Fields.text("https://");
        MultiField<Tag> tags = IdeaFields.tags(window).framed();
        dialog = new FormDialog(window, "New text or link", 500, "Add to library", () -> {
            Resource draft = new Resource();
            draft.setTitle(title.getText());
            draft.setType(type.getValue());
            draft.setBody(type.getValue().isText() ? body.getText() : "");
            draft.setUrl(type.getValue().isLink() ? url.getText() : "");
            draft.setTags(tags.getValues());
            created = window.getApp().library().create(draft);
        });
        dialog.getForm()
                .addPair("title", "Title", title, "type", "Type", type)
                .add("body", "Text", body)
                .add("url", "Web address", url)
                .add("tags", "Tags", tags);
        JPanel bodyRow = (JPanel) body.getParent();
        JPanel urlRow = (JPanel) url.getParent();
        urlRow.setVisible(false);
        type.onChange(value -> {
            bodyRow.setVisible(value.isText());
            urlRow.setVisible(value.isLink());
            dialog.build();
        });
    }

    public FormDialog getDialog() { return dialog; }

    /** The resource that was saved, or null. */
    public Resource getCreated() { return created; }

    public boolean open() {
        return dialog.open();
    }
}
