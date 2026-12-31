package com.contentvault.view.dialog;

import com.contentvault.view.MainFrame;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.idea.CapturePanel;

/** Quick capture on top of any screen (Ctrl+Shift+N). */
public class CaptureDialog {

    private final FormDialog dialog;

    public CaptureDialog(MainFrame window) {
        FormDialog[] created = new FormDialog[1];
        CapturePanel panel = new CapturePanel(window, idea -> {
            created[0].dispose();
            window.openIdea(idea);
        });
        dialog = new FormDialog(window, "Quick capture", 560, "Save to inbox", panel::save);
        created[0] = dialog;
        dialog.getForm().addFull(panel);
    }

    public FormDialog getDialog() { return dialog; }

    public boolean open() {
        return dialog.open();
    }
}
