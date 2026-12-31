package com.contentvault.view.component;

import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;
import javax.swing.KeyStroke;
import javax.swing.event.UndoableEditEvent;
import javax.swing.event.UndoableEditListener;
import javax.swing.text.JTextComponent;
import javax.swing.undo.CompoundEdit;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEdit;

/** Undo and redo inside one text field. Letters typed in quick succession are undone together. */
public final class TextUndo implements UndoableEditListener {

    private static final int PAUSE_MILLISECONDS = 700;
    private static final String KEY = "contentvault.undo";

    private final UndoManager manager = new UndoManager();
    private Burst burst;
    private long lastEdit;

    /** Letters typed without a pause. */
    private static final class Burst extends CompoundEdit {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean canUndo() { return true; }

        @Override
        public boolean isInProgress() { return false; }
    }

    private TextUndo() {
    }

    public static void install(JTextComponent field) {
        TextUndo undo = new TextUndo();
        field.getDocument().addUndoableEditListener(undo);
        field.putClientProperty(KEY, undo);
        bind(field, "ctrl Z", () -> {
            if (undo.manager.canUndo()) {
                undo.burst = null;
                undo.manager.undo();
            }
        });
        Runnable redo = () -> {
            if (undo.manager.canRedo()) {
                undo.manager.redo();
            }
        };
        bind(field, "ctrl Y", redo);
        bind(field, "ctrl shift Z", redo);
    }

    private static void bind(JTextComponent field, String key, Runnable action) {
        field.getInputMap().put(KeyStroke.getKeyStroke(key), key);
        field.getActionMap().put(key, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) { action.run(); }
        });
    }

    /** Puts new text in a field and forgets the old text, so undo cannot bring back another idea's words. */
    public static void replaceText(JTextComponent field, String text) {
        field.setText(text);
        field.setCaretPosition(0);
        if (field.getClientProperty(KEY) instanceof TextUndo undo) {
            undo.manager.discardAllEdits();
            undo.burst = null;
        }
    }

    @Override
    public void undoableEditHappened(UndoableEditEvent event) {
        UndoableEdit edit = event.getEdit();
        long now = System.currentTimeMillis();
        if (burst == null || now - lastEdit > PAUSE_MILLISECONDS || !burst.addEdit(edit)) {
            burst = new Burst();
            burst.addEdit(edit);
            manager.addEdit(burst);
        }
        lastEdit = now;
    }
}
