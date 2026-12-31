package com.contentvault.view.component;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;
import com.formdev.flatlaf.FlatClientProperties;

/** A row of buttons of which exactly one is on, such as Grid, List and Table. */
public class Switcher<T> extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Map<T, JToggleButton> buttons = new LinkedHashMap<>();
    private final ButtonGroup group = new ButtonGroup();
    private final transient Consumer<T> whenChanged;

    public Switcher(Consumer<T> whenChanged) {
        super(new RowLayout(2));
        this.whenChanged = whenChanged;
        setOpaque(false);
        Panels.pad(this, 2, 2, 2, 2);
    }

    /** @param icon name of an icon, or null for text only */
    public Switcher<T> add(T value, String text, String icon) {
        JToggleButton button = new JToggleButton(text, icon == null ? null : Icons.get(icon, 14));
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        button.putClientProperty(FlatClientProperties.STYLE, "toolbar.selectedBackground: $Vault.card; toolbar.hoverBackground: null");
        button.setFont(Theme.font(Theme.SMALL));
        button.setForeground(Theme.color("secondary"));
        button.setMargin(new Insets(3, 9, 3, 9));
        button.addActionListener(event -> whenChanged.accept(value));
        buttons.put(value, button);
        group.add(button);
        add(button);
        return this;
    }

    /** Shows a value as chosen without reporting a change. */
    public void setValue(T value) {
        buttons.get(value).setSelected(true);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.color("hover"));
        g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));
        g.dispose();
    }
}
