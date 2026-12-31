package com.contentvault.view.component;

import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JPanel;

import com.contentvault.model.Label;
import com.contentvault.view.theme.Theme;

/** Shows several chosen values as chips, with a button to add or remove more. */
public class MultiField<T> extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient Supplier<List<T>> options;
    private final transient Function<T, String> name;
    private final transient Function<T, Icon> icon;
    private final JButton addButton;
    private final String addText;
    private boolean framed;
    private transient Consumer<T> whenOpened;
    private transient Function<String, T> creator;
    private transient Consumer<List<T>> whenChanged = values -> { };
    private transient List<T> values = new ArrayList<>();

    public MultiField(Supplier<List<T>> options, Function<T, String> name, Function<T, Icon> icon, String addText) {
        super(new WrapLayout(4, 4));
        this.options = options;
        this.name = name;
        this.icon = icon;
        this.addText = addText;
        setOpaque(false);
        addButton = Buttons.quiet(addText, null, this::open);
        addButton.setMargin(new java.awt.Insets(2, 6, 2, 6));
        addButton.setForeground(Theme.color("placeholder"));
        addButton.getAccessibleContext().setAccessibleName(addText);
        rebuild();
    }

    public static <L extends Label> MultiField<L> of(Supplier<List<L>> labels, String addText) {
        return new MultiField<>(labels, Label::getName, ShapeIcon::dot, addText);
    }

    public MultiField<T> withCreator(Function<String, T> create) {
        creator = create;
        return this;
    }

    /** Lets a click on a chip open what it stands for. Without this, a click opens the list. */
    public MultiField<T> onOpen(Consumer<T> listener) {
        whenOpened = listener;
        return this;
    }

    /** Draws a border like that of a text field, for use in forms. */
    public MultiField<T> framed() {
        framed = true;
        Panels.pad(this, 4, 4, 4, 4);
        return this;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (framed) {
            TextBox.paintFrame(this, graphics, Theme.color("fieldLine"));
        }
    }

    public MultiField<T> onChange(Consumer<List<T>> listener) {
        whenChanged = listener;
        return this;
    }

    public List<T> getValues() { return new ArrayList<>(values); }

    public void setValues(List<T> newValues) {
        if (!newValues.equals(values)) {
            values = new ArrayList<>(newValues);
            rebuild();
        }
    }

    /** Without editing, only the chips are left. */
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        rebuild();
    }

    private void rebuild() {
        removeAll();
        for (T value : values) {
            Chip chip = new Chip(name.apply(value), icon.apply(value));
            if (isEnabled()) {
                chip.removable(name.apply(value), () -> {
                    List<T> rest = getValues();
                    rest.remove(value);
                    change(rest);
                });
            }
            chip.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    if (whenOpened == null) {
                        open();
                    } else {
                        whenOpened.accept(value);
                    }
                }
            });
            add(chip);
        }
        if (isEnabled()) {
            addButton.setText(values.isEmpty() ? addText : "+");
            add(addButton);
        } else if (values.isEmpty()) {
            add(Panels.pad(Texts.muted("None"), 3, 6, 3, 6));
        }
        revalidate();
        repaint();
    }

    private void change(List<T> newValues) {
        setValues(newValues);
        whenChanged.accept(getValues());
    }

    private void open() {
        if (!isEnabled()) {
            return;
        }
        Picker<T> picker = new Picker<>(options.get(), name, icon, values, true).onChange(this::change);
        if (creator != null) {
            picker.withCreator(creator);
        }
        picker.open(addButton);
    }
}
