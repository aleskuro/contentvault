package com.contentvault.view.component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.util.InputParser;
import com.contentvault.util.ValidationException;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;
import com.formdev.flatlaf.FlatClientProperties;

/**
 * A text field for something other than text, such as a date or a number. It
 * checks the text when someone leaves the field and shows what is wrong below it.
 */
public class ParsedField<T> extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final JTextField field;
    private final JLabel message = Texts.error("");
    private final transient Function<String, T> parser;
    private final transient Function<T, String> writer;
    private transient Consumer<T> whenChanged = value -> { };
    private transient T value;

    private ParsedField(String placeholder, Function<String, T> parser, Function<T, String> writer) {
        super(new ColumnLayout(3));
        setOpaque(false);
        this.parser = parser;
        this.writer = writer;
        field = Fields.text(placeholder);
        field.setColumns(9);
        message.setVisible(false);
        add(field);
        add(message);
        field.addActionListener(event -> commit());
        Fields.onFocusLost(field, this::commit);
        Fields.onType(field, () -> showProblem(null));
    }

    /** A date with a calendar button. */
    public static ParsedField<LocalDate> date() {
        ParsedField<LocalDate> date = new ParsedField<>("YYYY-MM-DD", InputParser::parseDate, LocalDate::toString);
        JButton button = Buttons.icon("calendar", "Choose a date", () -> date.openCalendar(date));
        button.setIcon(Icons.get("calendar", 14));
        button.setForeground(Theme.color("muted"));
        date.field.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_COMPONENT, button);
        Fields.onKey(date.field, "alt DOWN", () -> date.openCalendar(date));
        return date;
    }

    public static ParsedField<LocalTime> time() {
        return new ParsedField<>("HH:MM", InputParser::parseTime, TIME::format);
    }

    /** An effort estimate in hours. */
    public static ParsedField<Integer> effort() {
        return new ParsedField<>("Hours", InputParser::parseEffort, String::valueOf);
    }

    private void openCalendar(ParsedField<LocalDate> date) {
        Popover[] popover = new Popover[1];
        MonthPicker picker = new MonthPicker(date.value, chosen -> {
            popover[0].close();
            date.field.setText(chosen == null ? "" : chosen.toString());
            date.commit();
        });
        popover[0] = Popover.open(date.field, picker, picker, null);
    }

    public ParsedField<T> named(String name) {
        field.getAccessibleContext().setAccessibleName(name);
        return this;
    }

    /** Runs when a new, valid value was entered. If the listener rejects it, the reason is shown here. */
    public ParsedField<T> onChange(Consumer<T> listener) {
        whenChanged = listener;
        return this;
    }

    public JTextField getField() { return field; }

    /** Shows a value, unless someone is typing in the field right now or still has to correct a mistake. */
    public void setValue(T newValue) {
        boolean editing = (field.isFocusOwner() || message.isVisible()) && Objects.equals(newValue, value);
        value = newValue;
        if (!editing) {
            TextUndo.replaceText(field, newValue == null ? "" : writer.apply(newValue));
            showProblem(null);
        }
    }

    /** The value as typed. Throws a {@link ValidationException} when it cannot be read. */
    public T getValue() {
        return parser.apply(field.getText());
    }

    /** Reads the text and reports the new value. */
    public void commit() {
        try {
            T typed = parser.apply(field.getText());
            boolean changed = !Objects.equals(typed, value);
            if (changed) {
                whenChanged.accept(typed);
                value = typed;
            }
            showProblem(null);
            String text = typed == null ? "" : writer.apply(typed);
            if (!text.equals(field.getText())) {
                TextUndo.replaceText(field, text); // For example 2027/3/5 becomes 2027-03-05.
            }
        } catch (ValidationException problem) {
            showProblem(problem.getMessage());
        }
    }

    public void showProblem(String text) {
        Fields.showError(field, text);
        message.setText(text);
        if (message.isVisible() != (text != null)) {
            message.setVisible(text != null);
            revalidate();
        }
    }
}
