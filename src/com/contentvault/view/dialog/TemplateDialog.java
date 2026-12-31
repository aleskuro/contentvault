package com.contentvault.view.dialog;

import javax.swing.JTextField;

import com.contentvault.model.Idea;
import com.contentvault.model.IdeaTemplate;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.TextBox;

/** Names a template. The content comes from an idea, or stays as it is when an existing template is renamed. */
public class TemplateDialog {

    private final FormDialog dialog;

    private TemplateDialog(MainFrame window, String title, String name, String description, Saver saver) {
        JTextField nameField = Fields.text("For example: Product review");
        TextBox descriptionBox = new TextBox("When should someone use it?", 2);
        nameField.setText(name);
        descriptionBox.setText(description);
        dialog = new FormDialog(window, title, 420, "Save template",
                () -> saver.save(nameField.getText(), descriptionBox.getText()));
        dialog.getForm().add("name", "Name", nameField).add("description", "Description", descriptionBox);
    }

    @FunctionalInterface
    private interface Saver {
        void save(String name, String description);
    }

    public static TemplateDialog fromIdea(MainFrame window, Idea idea) {
        return new TemplateDialog(window, "Save as template", "", "", (name, description) -> {
            window.getApp().ideas().saveAsTemplate(idea, name, description);
            window.toast("Template saved. Choose it when you create an idea.");
        });
    }

    public static TemplateDialog rename(MainFrame window, IdeaTemplate template) {
        return new TemplateDialog(window, "Edit template", template.getName(), template.getDescription(),
                (name, description) -> window.getApp().ideas().saveTemplate(template, name, description));
    }

    public FormDialog getDialog() { return dialog; }

    public boolean open() {
        return dialog.open();
    }
}
