package com.contentvault.view.component;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import javax.swing.Icon;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

import com.formdev.flatlaf.FlatClientProperties;

/** Small pictures to choose one of, for colours and icons. */
public class SwatchField<T> extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient Map<T, JToggleButton> buttons = new LinkedHashMap<>();
    private transient T value;

    /** @param name what a screen reader and the tooltip say about a picture */
    public SwatchField(List<T> options, Function<T, Icon> icon, Function<T, String> name) {
        super(new WrapLayout(2, 2));
        setOpaque(false);
        for (T option : options) {
            JToggleButton button = new JToggleButton(icon.apply(option));
            button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
            button.setToolTipText(name.apply(option));
            button.getAccessibleContext().setAccessibleName(name.apply(option));
            button.addActionListener(event -> setValue(option));
            buttons.put(option, button);
            add(button);
        }
    }

    public T getValue() { return value; }

    public final void setValue(T newValue) {
        value = newValue;
        buttons.forEach((option, button) -> button.setSelected(option.equals(newValue)));
    }

    /** A filled circle, larger than the dot of a chip. */
    public static Icon circle(Color color) {
        return new Icon() {
            @Override
            public int getIconWidth() { return 16; }

            @Override
            public int getIconHeight() { return 16; }

            @Override
            public void paintIcon(java.awt.Component component, java.awt.Graphics graphics, int x, int y) {
                java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.fillOval(x + 1, y + 1, 14, 14);
                g.dispose();
            }
        };
    }
}
