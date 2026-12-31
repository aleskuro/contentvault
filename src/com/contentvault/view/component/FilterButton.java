package com.contentvault.view.component;

import java.awt.Insets;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingConstants;

import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** A button that opens a list to filter by, and then shows what was chosen, such as "Tag: audio +1". */
public class FilterButton<T> extends JButton {

    private static final long serialVersionUID = 1L;

    private final String name;
    private final transient Function<T, String> text;
    private transient List<T> values = List.of();

    public FilterButton(String name, Supplier<List<T>> options, Function<T, String> text, Function<T, Icon> icon, Runnable whenChanged) {
        this.name = name;
        this.text = text;
        Texts.plain(this);
        addActionListener(event -> new Picker<>(options.get(), text, icon, values, true).withNone("All").onChange(chosen -> {
            setValues(chosen);
            whenChanged.run();
        }).open(this));
        setValues(List.of());
    }

    public List<T> getValues() { return values; }

    public final void setValues(List<T> newValues) {
        values = List.copyOf(newValues);
        show(this, name, values.stream().map(text).toList());
    }

    /** Shows the name of a filter and the values that are chosen. */
    public static void show(JButton button, String name, List<String> chosen) {
        String first = chosen.isEmpty() ? "" : ": " + chosen.get(0);
        String more = chosen.size() > 1 ? " +" + (chosen.size() - 1) : "";
        button.setText(name + first + more);
        button.setIcon(Icons.get("chevron-down", 12));
        button.setHorizontalTextPosition(SwingConstants.LEFT);
        button.setForeground(Theme.color(chosen.isEmpty() ? "secondary" : "accent"));
        makeSmall(button);
    }

    public static void makeSmall(JButton button) {
        button.setFont(Theme.font(Theme.SMALL));
        button.setMargin(new Insets(4, 10, 4, 8));
    }
}
