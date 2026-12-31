package com.contentvault.view.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.plaf.basic.BasicGraphicsUtils;

import com.contentvault.view.theme.Theme;

/** A text box for several lines. It grows with its text, so there is never a scroll bar inside a scroll bar. */
public class TextBox extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextArea area;
    private final boolean framed;

    public TextBox(String placeholder, int rows) {
        this(placeholder, rows, Theme.font(Theme.BODY), true);
    }

    /** @param framed false for a box that looks like plain text until someone types in it */
    public TextBox(String placeholder, int rows, Font font, boolean framed) {
        super(new BorderLayout());
        this.framed = framed;
        setOpaque(false);
        area = new Area(placeholder);
        area.setFont(font);
        area.setRows(rows);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        // Tab moves to the next field instead of typing a tab.
        area.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
        area.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
        area.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) { repaint(); }

            @Override
            public void focusLost(FocusEvent event) { repaint(); }
        });
        TextUndo.install(area);
        add(area);
        if (framed) {
            Panels.pad(this, 7, 9, 8, 9);
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) { area.requestFocusInWindow(); }
        });
    }

    /** A title that can be edited in place. It is a single line of text, so Enter leaves the field. */
    public static TextBox title(float size) {
        TextBox box = new TextBox("Title", 1, Theme.semibold(size), false);
        box.area.getDocument().putProperty("filterNewlines", Boolean.TRUE);
        Fields.onKey(box.area, "ENTER", box.area::transferFocus);
        return box;
    }

    public JTextArea getArea() { return area; }

    public String getText() { return area.getText(); }

    public void setText(String text) { TextUndo.replaceText(area, text); }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (framed) {
            boolean wrong = getClientProperty("JComponent.outline") != null;
            paintFrame(this, graphics, Theme.color(wrong ? "danger" : area.isFocusOwner() ? "accent" : "fieldLine"));
        }
    }

    /** Draws the same background and border as a one-line text field. */
    static void paintFrame(JPanel panel, Graphics graphics, Color line) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, panel.getWidth() - 1, panel.getHeight() - 1, 10, 10);
        g.setColor(Theme.color("card"));
        g.fill(shape);
        g.setColor(line);
        g.draw(shape);
        g.dispose();
    }

    /** A text area with a hint while it is empty. */
    private static final class Area extends JTextArea {

        private static final long serialVersionUID = 1L;
        private final String placeholder;

        Area(String placeholder) {
            this.placeholder = placeholder;
            getAccessibleContext().setAccessibleName(placeholder);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            if (getText().isEmpty() && getWidth() > 0) { // Make room for a hint of several lines.
                int lines = WrappedText.wrap(placeholder, getFontMetrics(getFont()), getWidth(), 6).size();
                size.height = Math.max(size.height, lines * getRowHeight());
            }
            return size;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (!getText().isEmpty()) {
                return;
            }
            Insets insets = getInsets();
            graphics.setFont(getFont());
            graphics.setColor(Theme.color("placeholder"));
            int y = insets.top + graphics.getFontMetrics().getAscent();
            for (String line : WrappedText.wrap(placeholder, getFontMetrics(getFont()), getWidth(), 6)) {
                BasicGraphicsUtils.drawString(this, (Graphics2D) graphics, line, insets.left, y);
                y += getRowHeight();
            }
        }
    }
}
