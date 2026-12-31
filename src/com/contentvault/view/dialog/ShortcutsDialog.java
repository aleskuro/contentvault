package com.contentvault.view.dialog;

import javax.swing.JPanel;

import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Chip;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Texts;

/** Lists the keyboard shortcuts. */
public class ShortcutsDialog {

    private static final String[][] SHORTCUTS = {
        {"New idea", "Ctrl+N"},
        {"Quick capture", "Ctrl+Shift+N"},
        {"Search everything", "Ctrl+K"},
        {"Search this page", "Ctrl+F"},
        {"Undo", "Ctrl+Z"},
        {"Redo", "Ctrl+Y"},
        {"Save a form", "Ctrl+Enter"},
        {"Go back", "Alt+Left"},
        {"Open the first nine pages", "Alt+1 to Alt+9"},
        {"Move through a list", "Up and Down"},
        {"Open the item you are on", "Enter"},
        {"Tick or untick an idea", "Space"},
        {"Move the ticked ideas to the trash", "Delete"},
        {"Duplicate the ticked ideas", "Ctrl+D"},
        {"Tick every idea on the page", "Ctrl+A"},
        {"Close a menu or window, or stop dragging", "Esc"},
        {"Show this list", "F1"},
    };

    private final FormDialog dialog;

    public ShortcutsDialog(MainFrame window) {
        dialog = new FormDialog(window, "Keyboard shortcuts", 440, "Done", () -> { }).withoutCancel();
        dialog.getForm().addFull(createList());
    }

    /** The same list is part of the settings. */
    public static JPanel createList() {
        JPanel list = Panels.column(7);
        for (String[] shortcut : SHORTCUTS) {
            list.add(Panels.sides(Texts.body(shortcut[0]), new Chip(shortcut[1], null)));
        }
        return list;
    }

    public FormDialog getDialog() { return dialog; }

    public boolean open() {
        return dialog.open();
    }
}
