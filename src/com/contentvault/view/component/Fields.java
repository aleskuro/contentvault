package com.contentvault.view.component;

import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

import com.formdev.flatlaf.FlatClientProperties;

import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** Helpers for text fields and keyboard shortcuts. */
public final class Fields {

    private Fields() {
    }

    public static JTextField text(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        TextUndo.install(field);
        return field;
    }

    /** A search box. Runs the action shortly after typing stops, so every letter does not start a search. */
    public static JTextField search(String placeholder, Runnable action) {
        JTextField field = text(placeholder);
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Icons.get("search", 14, Theme.color("muted")));
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        field.getAccessibleContext().setAccessibleName(placeholder);
        Timer delay = new Timer(180, event -> action.run());
        delay.setRepeats(false);
        onType(field, delay::restart);
        return field;
    }

    /** Makes a field taller, for the main input of a page. */
    public static void makeLarge(JTextField field) {
        field.setMargin(new Insets(9, 10, 9, 10));
    }

    /** Runs an action every time the text changes. */
    public static void onType(JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { action.run(); }

            @Override
            public void removeUpdate(DocumentEvent event) { action.run(); }

            @Override
            public void changedUpdate(DocumentEvent event) { }
        });
    }

    public static void onFocusLost(JComponent field, Runnable action) {
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                if (!event.isTemporary()) {
                    action.run();
                }
            }
        });
    }

    /** Runs an action for a key, such as "ctrl ENTER", while the component or something inside it has the focus. */
    public static void onKey(JComponent component, String key, Runnable action) {
        component.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), key);
        onOwnKey(component, key, action);
    }

    /** The same, but not for a button or field inside the component. Those keep the key for themselves. */
    public static void onOwnKey(JComponent component, String key, Runnable action) {
        component.getInputMap().put(KeyStroke.getKeyStroke(key), key);
        component.getActionMap().put(key, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) { action.run(); }
        });
    }

    /** Marks a field as wrong and explains why, or clears the mark when the message is null. */
    public static void showError(JComponent field, String message) {
        field.putClientProperty(FlatClientProperties.OUTLINE, message == null ? null : FlatClientProperties.OUTLINE_ERROR);
        field.setToolTipText(message);
    }
}
