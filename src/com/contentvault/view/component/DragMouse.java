package com.contentvault.view.component;

import java.awt.AlphaComposite;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;

/** Lets a card be dragged with the mouse. A faded picture of it follows the pointer, and Escape puts it back. */
public final class DragMouse extends MouseAdapter {

    /** What happens during a drag. */
    public interface Handler {
        /** The pointer moved. The point is relative to the dragged component. */
        void dragged(Component source, Point point);

        void dropped();

        /** The drag ended without a drop. */
        void cancelled();
    }

    /** Smaller movements still count as a click. */
    private static final int THRESHOLD = 5;

    private final JComponent source;
    private final Handler handler;
    private final KeyEventDispatcher escape = this::keyPressed;
    private Point start;
    private Ghost ghost;

    private DragMouse(JComponent source, Handler handler) {
        this.source = source;
        this.handler = handler;
    }

    public static void install(JComponent source, Handler handler) {
        DragMouse mouse = new DragMouse(source, handler);
        source.addMouseListener(mouse);
        source.addMouseMotionListener(mouse);
    }

    @Override
    public void mousePressed(MouseEvent event) {
        start = SwingUtilities.isLeftMouseButton(event) ? event.getPoint() : null;
    }

    @Override
    public void mouseDragged(MouseEvent event) {
        if (start == null || ghost == null && start.distance(event.getPoint()) < THRESHOLD) {
            return;
        }
        if (ghost == null) {
            ghost = new Ghost(source, start);
            KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(escape);
        }
        ghost.moveTo(event);
        handler.dragged(source, event.getPoint());
    }

    @Override
    public void mouseReleased(MouseEvent event) {
        if (ghost != null) {
            stop();
            handler.dropped();
        }
        start = null;
    }

    private boolean keyPressed(KeyEvent event) {
        if (event.getID() != KeyEvent.KEY_PRESSED || event.getKeyCode() != KeyEvent.VK_ESCAPE) {
            return false;
        }
        stop();
        start = null; // Ignores the rest of the movement.
        handler.cancelled();
        return true;
    }

    private void stop() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(escape);
        ghost.remove();
        ghost = null;
    }

    /** The picture under the pointer. */
    private static final class Ghost extends JComponent {

        private static final long serialVersionUID = 1L;
        private final transient BufferedImage picture;
        private final Point grip;
        private final JLayeredPane layers;

        Ghost(JComponent source, Point grip) {
            this.grip = grip;
            picture = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = picture.createGraphics();
            source.paint(g);
            g.dispose();
            JRootPane root = SwingUtilities.getRootPane(source);
            layers = root.getLayeredPane();
            setSize(source.getSize());
            setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            layers.add(this, JLayeredPane.DRAG_LAYER);
        }

        void moveTo(MouseEvent event) {
            Point point = SwingUtilities.convertPoint(event.getComponent(), event.getPoint(), layers);
            setLocation(point.x - grip.x, point.y - grip.y);
        }

        void remove() {
            layers.remove(this);
            layers.repaint(getBounds());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
            g.drawImage(picture, 0, 0, null);
            g.dispose();
        }
    }
}
