package com.contentvault.view.component;

import java.util.HashMap;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.util.ValidationException;

/** Form fields with their names above them and error messages below them. */
public class Form extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Map<String, JComponent> fields = new HashMap<>();
    private final Map<String, JLabel> messages = new HashMap<>();
    /** For problems that do not belong to a field on this form. */
    private final JLabel general = Texts.error("");

    public Form() {
        super(new ColumnLayout(12));
        setOpaque(false);
        general.setVisible(false);
        add(general);
    }

    /** @param key the name that validation messages use for this field */
    public Form add(String key, String name, JComponent field) {
        super.add(row(key, name, field), getComponentCount() - 1);
        return this;
    }

    /** Two fields side by side. */
    public Form addPair(String key1, String name1, JComponent field1, String key2, String name2, JComponent field2) {
        JPanel pair = Panels.with(new RowLayout(12, true));
        pair.add(row(key1, name1, field1), RowLayout.GROW);
        pair.add(row(key2, name2, field2), RowLayout.GROW);
        super.add(pair, getComponentCount() - 1);
        return this;
    }

    public Form addFull(JComponent component) {
        super.add(component, getComponentCount() - 1);
        return this;
    }

    private JPanel row(String key, String name, JComponent field) {
        JLabel label = Texts.field(name);
        label.setLabelFor(field);
        JLabel message = Texts.error("");
        message.setVisible(false);
        fields.put(key, field);
        messages.put(key, message);
        return Panels.column(5, label, field, message);
    }

    public void clearErrors() {
        for (String key : fields.keySet()) {
            mark(fields.get(key), null);
            messages.get(key).setVisible(false);
        }
        general.setVisible(false);
        revalidate();
        repaint();
    }

    /** Shows every message next to its field and moves the focus to the first wrong one. */
    public void showErrors(ValidationException problem) {
        clearErrors();
        JComponent first = null;
        for (Map.Entry<String, String> error : problem.getErrors().entrySet()) {
            JComponent field = fields.get(error.getKey());
            JLabel message = field == null ? general : messages.get(error.getKey());
            message.setText(error.getValue());
            message.setVisible(!(field instanceof ParsedField));
            if (field != null) {
                mark(field, error.getValue());
                first = first == null ? field : first;
            }
        }
        if (first != null) {
            focusTarget(first).requestFocusInWindow();
        }
        revalidate();
        repaint();
    }

    /** Parsed fields show the message themselves. */
    private static void mark(JComponent field, String message) {
        if (field instanceof ParsedField<?> parsed) {
            parsed.showProblem(message);
        } else {
            Fields.showError(field, message);
        }
    }

    private static JComponent focusTarget(JComponent field) {
        return field instanceof TextBox box ? box.getArea() : field instanceof ParsedField<?> parsed ? parsed.getField() : field;
    }

    public void showProblem(String text) {
        clearErrors();
        general.setText(text);
        general.setVisible(true);
        revalidate();
    }
}
