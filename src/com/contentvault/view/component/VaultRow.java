package com.contentvault.view.component;

import java.awt.Container;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.contentvault.view.theme.Theme;

/** One clickable line in a list. It lights up under the mouse and works with the keyboard. */
public class VaultRow extends JPanel {

    private static final long serialVersionUID = 1L;

    private boolean hovered;
    private boolean selected;

    /** @param open what a click does, or null for a line that cannot be clicked */
    public VaultRow(String accessibleName, Runnable open) {
        super(new RowLayout(9));
        setOpaque(false);
        setFocusable(open != null);
        Panels.pad(this, 8, 10, 8, 10);
        getAccessibleContext().setAccessibleName(accessibleName);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (open != null && SwingUtilities.isLeftMouseButton(event)) {
                    open.run();
                }
            }

            @Override
            public void mouseEntered(MouseEvent event) { setHovered(true); }

            @Override
            public void mouseExited(MouseEvent event) { setHovered(contains(event.getPoint())); }
        });
        if (open != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Fields.onOwnKey(this, "ENTER", open);
            Fields.onOwnKey(this, "DOWN", () -> moveFocus(1));
            Fields.onOwnKey(this, "UP", () -> moveFocus(-1));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent event) {
                    scrollRectToVisible(new Rectangle(0, 0, getWidth(), getHeight()));
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent event) { repaint(); }
            });
        }
    }

    /** Goes to the next or previous line of the same list. */
    private void moveFocus(int step) {
        focusRow(getParent(), getParent().getComponentZOrder(this) + step, step);
    }

    /** Puts the focus on the first line of a list. */
    public static void focusFirst(Container list) {
        focusRow(list, 0, 1);
    }

    /** Headings between the lines are skipped. */
    private static void focusRow(Container list, int start, int step) {
        for (int place = start; place >= 0 && place < list.getComponentCount(); place += step) {
            if (list.getComponent(place) instanceof VaultRow row && row.isFocusable()) {
                row.requestFocusInWindow();
                return;
            }
        }
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    private void setHovered(boolean hovered) {
        this.hovered = hovered;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (!hovered && !selected && !isFocusOwner()) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 14, 14);
        if (hovered || selected) {
            g.setColor(Theme.color(selected ? "accentSoft" : "hover"));
            g.fill(shape);
        }
        if (isFocusOwner()) {
            g.setColor(Theme.color("accent"));
            g.draw(shape);
        }
        g.dispose();
    }
}
