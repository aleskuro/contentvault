package com.contentvault.view.workspace;

import java.nio.file.Path;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Resource;
import com.contentvault.model.VaultModel;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.FileDialogs;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.ResourceDialog;
import com.contentvault.view.library.ResourceText;
import com.contentvault.view.library.Uploads;

/** Files, texts and links from the content library that belong to the idea. */
public class AssetsTab extends IdeaTab {

    private static final long serialVersionUID = 1L;

    private final JPanel rows = Panels.column(0);

    public AssetsTab(IdeaEditor editor) {
        super(editor);
        JButton[] link = new JButton[1];
        link[0] = Buttons.secondary("From the library", "library", () -> openPicker(link[0]));
        JPanel buttons = Panels.row(8, link[0], Buttons.secondary("New text or link", "plus", this::create),
                Buttons.secondary("Upload files", "upload", () -> upload(FileDialogs.chooseFiles(this, true))));
        buttons.setVisible(editor.canEdit());
        add(IdeaEditor.section("Assets", "Everything you add here is also in the Content Library.", buttons, rows));
        if (editor.canEdit()) {
            Uploads.acceptDrops(this, this::upload);
        }
    }

    @Override
    public void refresh() {
        rows.removeAll();
        List<Resource> linked = VaultModel.withoutTrashed(editor.getIdea().getResources());
        if (linked.isEmpty()) {
            rows.add(new EmptyState("paperclip", "No assets yet", "Upload files, drop them here, or pick something from the library."));
        }
        for (Resource resource : linked) {
            VaultRow row = new VaultRow(resource.getTitle(), () -> editor.getWindow().openResource(resource));
            row.add(new JLabel(ChoiceField.iconOf(resource.getType())));
            row.add(Texts.body(resource.getTitle()), RowLayout.GROW);
            row.add(Texts.muted(ResourceText.summary(resource)));
            if (editor.canEdit()) {
                row.add(Buttons.icon("unlink", "Remove from this idea", () -> editor.update(idea -> idea.getResources().remove(resource))));
            }
            rows.add(row);
        }
    }

    private void upload(List<Path> files) {
        Uploads.toLibrary(editor.getWindow(), files, added -> editor.update(idea -> idea.getResources().addAll(added)));
    }

    private void openPicker(JButton anchor) {
        List<Resource> choices = editor.getApp().getModel().getResources().stream().filter(Resource::isActive).toList();
        if (choices.isEmpty()) {
            editor.getWindow().toast("The library is still empty. Upload a file or add a text first.");
            return;
        }
        new Picker<>(choices, Resource::getTitle, resource -> ChoiceField.iconOf(resource.getType()), editor.getIdea().getResources(), true)
                .onChange(chosen -> editor.update(idea -> idea.setResources(chosen))).open(anchor);
    }

    private void create() {
        ResourceDialog dialog = new ResourceDialog(editor.getWindow());
        if (dialog.open()) {
            editor.update(idea -> idea.getResources().add(dialog.getCreated()));
        }
    }
}
