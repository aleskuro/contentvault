package com.contentvault.view.component;

import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/**
 * Edits a list of short texts, one field per line. Enter adds a line,
 * Backspace in an empty line removes it, and the arrow keys move between lines.
 */
public class ListEditor extends JPanel {

    private static final long serialVersionUID = 1L;

    private final String placeholder;
    private final JPanel lines = Panels.column(4);
    private final List<JTextField> fields = new ArrayList<>();
    private final JButton addButton;
    private transient Runnable whenTyped = () -> { };
    private String extraName;
    private String extraIcon;
    private transient Consumer<String> extraAction;

    public ListEditor(String placeholder, String addText) {
        super(new ColumnLayout(4));
        this.placeholder = placeholder;
        setOpaque(false);
        add(lines);
        addButton = Buttons.quiet(addText, "plus", () -> insert(fields.size(), "").requestFocusInWindow());
        addButton.setForeground(Theme.color("muted"));
        add(Panels.wrap(0, addButton));
    }

    /** Runs on every keystroke. */
    public ListEditor onType(Runnable listener) {
        whenTyped = listener;
        return this;
    }

    /** Adds a button to every line that does something with its text. */
    public ListEditor withAction(String icon, String name, Consumer<String> action) {
        extraIcon = icon;
        extraName = name;
        extraAction = action;
        return this;
    }

    /** The lines that are not empty. */
    public List<String> getValues() {
        return fields.stream().map(field -> field.getText().trim()).filter(text -> !text.isEmpty()).toList();
    }

    public void setValues(List<String> values) {
        if (!values.equals(getValues())) {
            rebuild(values);
        }
    }

    /** Without editing, only the texts are left. */
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        addButton.setVisible(enabled);
        rebuild(getValues());
    }

    private void rebuild(List<String> values) {
        fields.clear();
        lines.removeAll();
        for (String value : values) {
            insert(fields.size(), value);
        }
        revalidate();
        repaint();
    }

    private JTextField insert(int index, String text) {
        JTextField field = Fields.text(placeholder);
        field.setText(text);
        field.getAccessibleContext().setAccessibleName(placeholder);
        JPanel row = Panels.with(new RowLayout(2));
        row.add(field, RowLayout.GROW);
        field.setEditable(isEnabled());
        if (extraAction != null && isEnabled()) {
            row.add(small(extraIcon, extraName, () -> {
                if (!field.getText().isBlank()) {
                    extraAction.accept(field.getText().trim());
                }
            }));
        }
        if (isEnabled()) {
            row.add(small("x", "Remove this line", () -> remove(field)));
        }
        fields.add(index, field);
        lines.add(row, index);

        Fields.onType(field, () -> whenTyped.run());
        field.addActionListener(event -> insert(fields.indexOf(field) + 1, "").requestFocusInWindow());
        Fields.onKey(field, "UP", () -> focus(fields.indexOf(field) - 1));
        Fields.onKey(field, "DOWN", () -> focus(fields.indexOf(field) + 1));
        field.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent event) {
                if (event.getKeyCode() == java.awt.event.KeyEvent.VK_BACK_SPACE && field.getText().isEmpty()) {
                    event.consume();
                    int position = fields.indexOf(field);
                    remove(field);
                    focus(Math.max(0, position - 1));
                }
            }
        });
        revalidate();
        repaint();
        return field;
    }

    private static JButton small(String icon, String name, Runnable action) {
        JButton button = Buttons.icon(icon, name, action);
        button.setIcon(Icons.get(icon, 14));
        button.setMargin(new Insets(4, 4, 4, 4));
        button.setForeground(Theme.color("muted"));
        return button;
    }

    private void remove(JTextField field) {
        int index = fields.indexOf(field);
        fields.remove(index);
        lines.remove(index);
        whenTyped.run();
        revalidate();
        repaint();
    }

    private void focus(int index) {
        if (index >= 0 && index < fields.size()) {
            fields.get(index).requestFocusInWindow();
        }
    }
}
