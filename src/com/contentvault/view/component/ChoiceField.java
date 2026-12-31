package com.contentvault.view.component;

import java.awt.Graphics;
import java.awt.Insets;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingConstants;

import com.formdev.flatlaf.FlatClientProperties;

import com.contentvault.model.Choice;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Label;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.ResourceType;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** A button that shows one value and opens a list to change it. */
public class ChoiceField<T> extends JButton {

    private static final long serialVersionUID = 1L;

    private static final int ARROW_SPACE = 24;
    private static final int ARROW_SIZE = 12;

    private final transient Supplier<List<T>> options;
    private final transient Function<T, String> name;
    private final transient Function<T, Icon> icon;
    private final String emptyText;
    private final boolean optional;
    private transient Function<String, T> creator;
    private transient Consumer<T> whenChanged = value -> { };
    private transient T value;
    private boolean hidesArrow;

    /**
     * @param emptyText what to show when nothing is chosen
     * @param optional  whether the value can be cleared
     */
    public ChoiceField(Supplier<List<T>> options, Function<T, String> name, Function<T, Icon> icon, String emptyText, boolean optional) {
        this.options = options;
        this.name = name;
        this.icon = icon;
        this.emptyText = emptyText;
        this.optional = optional;
        Texts.plain(this);
        setHorizontalAlignment(SwingConstants.LEFT);
        setIconTextGap(7);
        setMargin(new Insets(5, 8, 5, ARROW_SPACE)); // The text starts where it does in a text field.
        addActionListener(event -> open());
        setValue(null);
    }

    /** For a fixed set of choices, such as priorities. */
    public static <E extends Enum<E> & Choice> ChoiceField<E> of(Class<E> type, String emptyText, boolean optional) {
        return new ChoiceField<>(() -> List.of(type.getEnumConstants()), Choice::getLabel, ChoiceField::iconOf, emptyText, optional);
    }

    /** For labels people can add themselves, such as categories. */
    public static <L extends Label> ChoiceField<L> of(Supplier<List<L>> labels, String emptyText) {
        return new ChoiceField<>(labels, Label::getName, ShapeIcon::dot, emptyText, true);
    }

    /** The picture that belongs to a value, or null if it has none. */
    public static Icon iconOf(Choice choice) {
        if (choice instanceof IdeaStatus status) {
            return ShapeIcon.status(status);
        } else if (choice instanceof Priority priority) {
            return ShapeIcon.priority(priority);
        } else if (choice instanceof Platform platform) {
            return ShapeIcon.platform(platform);
        } else if (choice instanceof ResourceType type) {
            return Icons.get(type.getIcon(), 14);
        }
        return null;
    }

    /** Without a border until the mouse is over it, for toolbars. */
    public ChoiceField<T> flat() {
        putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        return this;
    }

    /** Like flat, and the arrow also waits for the mouse. For the property list beside an idea. */
    public ChoiceField<T> quiet() {
        hidesArrow = true;
        return flat();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (isEnabled() && (!hidesArrow || getModel().isRollover() || isFocusOwner())) {
            Icons.get("chevron-down", ARROW_SIZE, Theme.color("muted"))
                    .paintIcon(this, graphics, getWidth() - ARROW_SPACE + 5, (getHeight() - ARROW_SIZE) / 2);
        }
    }

    /** Offers to create what was typed in the list when nothing has that name. */
    public ChoiceField<T> withCreator(Function<String, T> create) {
        creator = create;
        return this;
    }

    public ChoiceField<T> onChange(Consumer<T> listener) {
        whenChanged = listener;
        return this;
    }

    public T getValue() { return value; }

    public final void setValue(T value) {
        this.value = value;
        setText(value == null ? emptyText : name.apply(value));
        setIcon(value == null ? null : icon.apply(value));
        setForeground(Theme.color(value == null ? "placeholder" : "text"));
    }

    private void open() {
        Picker<T> picker = new Picker<>(options.get(), name, icon, value == null ? List.of() : List.of(value), false);
        if (optional) {
            picker.withNone(emptyText);
        }
        if (creator != null) {
            picker.withCreator(creator);
        }
        picker.onChange(chosen -> {
            setValue(chosen.isEmpty() ? null : chosen.get(0));
            whenChanged.accept(value);
        });
        picker.open(this);
    }
}
