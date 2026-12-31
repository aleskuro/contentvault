package com.contentvault.view.component;

import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.view.theme.Theme;

/** Headline numbers in one row, or two when the window is narrow. Clicking a number opens the ideas behind it. */
public class StatStrip extends Card {

    private static final long serialVersionUID = 1L;
    private static final int NARROWEST = 112;

    public StatStrip() {
        super(new TileLayout(NARROWEST, Integer.MAX_VALUE, 0) {
            @Override
            protected int columnsFor(int count, int fitting) { return fitting >= count ? Math.max(1, count) : Math.min(fitting, (count + 1) / 2); }
        });
        Panels.pad(this, 4, 4, 4, 4);
    }

    public StatStrip add(String name, int value, String note, Runnable open) {
        add(new Cell(name, value, note, open));
        return this;
    }

    private static final class Cell extends JPanel {

        private static final long serialVersionUID = 1L;

        Cell(String name, int value, String note, Runnable open) {
            super(new ColumnLayout(3));
            setOpaque(false);
            Panels.pad(this, 10, 14, 10, 10);
            JLabel number = Texts.title(String.format("%,d", value));
            number.setFont(Theme.semibold(22));
            JLabel title = Texts.muted(name);
            add(title);
            add(number);
            JLabel detail = Texts.muted(note == null ? " " : note);
            detail.setFont(Theme.font(Theme.TINY));
            add(detail);
            getAccessibleContext().setAccessibleName(name + ": " + value);
            if (open != null) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setFocusable(true);
                Fields.onOwnKey(this, "ENTER", open);
                Fields.onOwnKey(this, "SPACE", open);
                addFocusListener(new FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent event) { title.setForeground(Theme.color("accent")); }

                    @Override
                    public void focusLost(FocusEvent event) { title.setForeground(Theme.color("muted")); }
                });
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent event) { open.run(); }

                    @Override
                    public void mouseEntered(MouseEvent event) { title.setForeground(Theme.color("accent")); }

                    @Override
                    public void mouseExited(MouseEvent event) { title.setForeground(Theme.color("muted")); }
                });
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            if (getX() > getParent().getInsets().left) { // Not before the first one in a row.
                graphics.setColor(Theme.color("line"));
                graphics.fillRect(0, 10, 1, getHeight() - 20);
            }
        }
    }
}
