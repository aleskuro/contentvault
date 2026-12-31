package com.contentvault.view.component;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import com.contentvault.view.theme.Theme;

/** A panel with rounded corners and a thin border. It can also act as one big button. */
public class Card extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int CORNER = 9;

    private Color fill = Theme.color("card");
    private Color line = Theme.color("line");
    private boolean hovered;
    private boolean selected;
    private boolean clickable;

    public Card(LayoutManager layout, Component... children) {
        super(layout);
        setOpaque(false);
        Panels.pad(this, 12, 14, 12, 14);
        for (Component child : children) {
            add(child);
        }
    }

    public Card colors(Color newFill, Color newLine) {
        fill = newFill;
        line = newLine;
        return this;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    /** Runs an action on click, and on Enter or Space when the card has the focus. */
    public Card onClick(String accessibleName, Runnable action) {
        clickable = true;
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getAccessibleContext().setAccessibleName(accessibleName);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) {
                    action.run();
                }
            }

            @Override
            public void mouseEntered(MouseEvent event) { setHovered(true); }

            @Override
            public void mouseExited(MouseEvent event) { setHovered(contains(event.getPoint())); }
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) { repaint(); }

            @Override
            public void focusLost(FocusEvent event) { repaint(); }
        });
        getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "open");
        getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "open");
        getActionMap().put("open", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) { action.run(); }
        });
        return this;
    }

    private void setHovered(boolean hovered) {
        this.hovered = hovered;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, CORNER * 2, CORNER * 2);
        g.setColor(selected ? Theme.color("accentSoft") : fill);
        g.fill(shape);
        boolean strong = selected || clickable && isFocusOwner();
        g.setColor(strong ? Theme.color("accent") : hovered ? Theme.color("checkLine") : line);
        if (g.getColor() != null) {
            g.draw(shape);
        }
        g.dispose();
    }
}
