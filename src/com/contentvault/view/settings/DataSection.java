package com.contentvault.view.settings;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.FileDialogs;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;

/** Exports, and where the data is kept. */
class DataSection extends SettingsSection {

    private static final long serialVersionUID = 1L;

    DataSection(MainFrame window) {
        super(window, "Export and data", null);
        add(Panels.column(8, Texts.strong("Export ideas"),
                WrappedText.muted("CSV opens in Excel and Google Sheets. JSON is meant for other programs. Ideas in the trash are left out."),
                Panels.wrap(8, Buttons.secondary("Export as CSV", "table-2", () -> exportIdeas("csv")),
                        Buttons.secondary("Export as JSON", "code", () -> exportIdeas("json")))));
        add(Panels.column(8, Texts.strong("Export the whole workspace"),
                WrappedText.muted("One JSON file with ideas, research, library items, labels, campaigns and calendar entries. Uploaded files are not part of it."),
                Panels.wrap(8, Buttons.secondary("Export workspace", "download", this::exportWorkspace))));
        add(Panels.column(8, Texts.strong("Where your data is"),
                WrappedText.body(app.getFolder().toString()),
                WrappedText.muted("Copy this folder while Content Vault is closed to make a full backup, including uploaded files."),
                Panels.wrap(8, Buttons.secondary("Open folder", "folder-open", () -> window.runWithFiles(() -> FileDialogs.openFile(app.getFolder()))))));
    }

    private void exportIdeas(String format) {
        List<Idea> ideas = app.getModel().getExistingIdeas();
        Path target = FileDialogs.chooseTarget(window, "content-vault-ideas-" + LocalDate.now() + "." + format);
        if (target != null) {
            window.runWithFiles(() -> {
                if (format.equals("csv")) {
                    app.export().exportCsv(ideas, target);
                } else {
                    app.export().exportJson(ideas, target);
                }
                window.toast("Exported to " + target.getFileName());
            });
        }
    }

    private void exportWorkspace() {
        Path target = FileDialogs.chooseTarget(window, "content-vault-" + LocalDate.now() + ".json");
        if (target != null) {
            window.runWithFiles(() -> {
                app.export().exportWorkspace(target);
                window.toast("Exported to " + target.getFileName());
            });
        }
    }
}
