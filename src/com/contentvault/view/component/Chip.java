package com.contentvault.view.component;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Label;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** A small rounded box with a name, such as a tag. */
public class Chip extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int LONGEST = 220;

    public Chip(String text, Icon icon) {
        super(new RowLayout(2));
        setOpaque(false);
        JLabel label = Texts.plain(new JLabel());
        label.setText(text);
        label.setIcon(icon);
        label.setIconTextGap(5);
        label.setFont(Theme.font(Theme.TINY + 0.5f));
        label.setForeground(Theme.color("secondary"));
        add(label, RowLayout.GROW); // A long name gives way to the button beside it.
        Panels.pad(this, 2, 7, 3, 8);
    }

    public static Chip of(Label label) {
        return new Chip(label.getName(), ShapeIcon.dot(label));
    }

    /** Adds a small button that removes the chip's value. */
    public Chip removable(String name, Runnable remove) {
        JButton button = Buttons.icon("x", "Remove " + name, remove);
        button.setIcon(Icons.get("x", 11));
        button.setMargin(new java.awt.Insets(1, 1, 1, 1));
        button.setForeground(Theme.color("muted"));
        add(button);
        Panels.pad(this, 1, 7, 1, 3);
        return this;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(Math.min(LONGEST, size.width), size.height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Color line = Theme.color("line");
        g.setColor(line);
        g.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 11, 11));
        g.dispose();
    }
}
