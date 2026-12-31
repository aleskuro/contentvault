package com.contentvault.view.component;

import java.awt.Window;
import java.util.function.Consumer;

import javax.swing.JTextField;

/** Short questions and messages. */
public final class Dialogs {

    private static final int WIDTH = 400;

    private Dialogs() {
    }

    /** Asks before something that cannot be taken back. Name the action on the button, such as "Delete". */
    public static boolean confirm(Window owner, String title, String message, String actionText) {
        FormDialog dialog = new FormDialog(owner, title, WIDTH, actionText, () -> { }).dangerous();
        dialog.getForm().addFull(WrappedText.body(message));
        return dialog.open();
    }

    /** Asks for one line of text. The action may throw a validation problem for the field "name". */
    public static boolean ask(Window owner, String title, String label, String initial, String actionText, Consumer<String> action) {
        JTextField field = Fields.text("");
        FormDialog dialog = new FormDialog(owner, title, WIDTH, actionText, () -> action.accept(field.getText()));
        dialog.getForm().add("name", label, field);
        field.setText(initial);
        field.selectAll();
        return dialog.open();
    }

    public static void message(Window owner, String title, String message) {
        FormDialog dialog = new FormDialog(owner, title, WIDTH, "OK", () -> { }).withoutCancel();
        dialog.getForm().addFull(WrappedText.body(message));
        dialog.open();
    }
}
