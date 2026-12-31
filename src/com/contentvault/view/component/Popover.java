package com.contentvault.view.component;

import java.awt.AWTEvent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import com.contentvault.view.theme.Theme;

/**
 * A floating box next to a button. It lives inside the same window, so text
 * fields in it can have the focus. Clicking outside or pressing Escape closes it.
 */
public final class Popover extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int SHADOW = 10;
    private static final int EDGE = 8;

    private final JComponent anchor;
    private final Rectangle part;
    private final JPanel box;
    private final Runnable whenClosed;

    private Popover(JComponent anchor, Rectangle part, JComponent content, Runnable whenClosed) {
        super(null);
        this.anchor = anchor;
        this.part = part;
        this.whenClosed = whenClosed;
        setOpaque(false);
        box = new Box(content);
        add(box);
        enableEvents(AWTEvent.MOUSE_WHEEL_EVENT_MASK); // Stops the page behind from scrolling.
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) { close(); }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        getActionMap().put("close", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) { close(); }
        });
    }

    /** Opens content next to a component and puts the cursor in the given field. */
    public static Popover open(JComponent anchor, JComponent content, JComponent focus, Runnable whenClosed) {
        return open(anchor, new Rectangle(0, 0, anchor.getWidth(), anchor.getHeight()), content, focus, whenClosed);
    }

    /** Opens content next to a part of a component, such as one cell of a table. */
    public static Popover open(JComponent anchor, Rectangle part, JComponent content, JComponent focus, Runnable whenClosed) {
        JRootPane root = SwingUtilities.getRootPane(anchor);
        if (root == null) {
            return null;
        }
        Popover popover = new Popover(anchor, part, content, whenClosed);
        JLayeredPane layers = root.getLayeredPane();
        popover.setBounds(0, 0, layers.getWidth(), layers.getHeight());
        layers.add(popover, JLayeredPane.POPUP_LAYER);
        popover.place();
        layers.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                layers.removeComponentListener(this);
                popover.close();
            }
        });
        popover.revalidate();
        popover.repaint();
        focus.requestFocusInWindow();
        return popover;
    }

    /** Closes whatever is open, before the window shows another page. */
    public static void closeAll(JRootPane root) {
        for (Component component : root.getLayeredPane().getComponentsInLayer(JLayeredPane.POPUP_LAYER)) {
            if (component instanceof Popover popover) {
                popover.close();
            }
        }
    }

    /** Below the anchor if there is room, otherwise above it, and never outside the window. */
    private void place() {
        Dimension size = box.getPreferredSize();
        int width = Math.min(size.width, getWidth() - 2 * EDGE);
        int height = Math.min(size.height, getHeight() - 2 * EDGE);
        Point below = SwingUtilities.convertPoint(anchor, part.x, part.y + part.height + 4, this);
        int x = Math.max(EDGE, Math.min(below.x - SHADOW, getWidth() - EDGE - width));
        int y = below.y - SHADOW / 2;
        if (y + height > getHeight() - EDGE) {
            int above = below.y - part.height - 8 - height + SHADOW;
            y = above >= EDGE ? above : getHeight() - EDGE - height;
        }
        box.setBounds(x, Math.max(EDGE, y), width, height);
    }

    /** Fits the box again after its content changed. */
    public void resize() {
        place();
        box.revalidate();
        repaint();
    }

    public void close() {
        if (getParent() == null) {
            return;
        }
        Component layers = getParent();
        getParent().remove(this);
        layers.repaint();
        anchor.requestFocusInWindow();
        if (whenClosed != null) {
            whenClosed.run();
        }
    }

    /** The visible part: rounded, with a soft shadow. */
    private static final class Box extends JPanel {

        private static final long serialVersionUID = 1L;

        Box(JComponent content) {
            super(new BorderLayout());
            setOpaque(false);
            Panels.pad(this, SHADOW / 2 + 1, SHADOW + 1, SHADOW + 5, SHADOW + 1);
            add(content);
            addMouseListener(new MouseAdapter() { }); // Clicks in the box are not clicks outside it.
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            double top = SHADOW / 2.0;
            double width = getWidth() - 2.0 * SHADOW;
            double height = getHeight() - top - SHADOW - 4;
            for (int spread = SHADOW; spread > 0; spread--) {
                g.setColor(Theme.fade(Theme.color("shadow"), 0.012));
                g.fill(new RoundRectangle2D.Double(SHADOW - spread, top - spread / 2.0 + 3, width + 2 * spread,
                        height + 1.5 * spread, 18 + spread, 18 + spread));
            }
            RoundRectangle2D shape = new RoundRectangle2D.Double(SHADOW + 0.5, top + 0.5, width - 1, height - 1, 16, 16);
            g.setColor(Theme.color("card"));
            g.fill(shape);
            g.setColor(Theme.color("fieldLine"));
            g.draw(shape);
            g.dispose();
        }
    }
}
