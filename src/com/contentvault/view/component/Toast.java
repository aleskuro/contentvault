package com.contentvault.view.component;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.Timer;

import com.contentvault.view.theme.Theme;

/** A short message at the bottom of the window that goes away by itself. */
public final class Toast extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int VISIBLE_MILLISECONDS = 5000;
    private static final int LONGEST = 560;
    private static final String KEY = "contentvault.toast";

    private Toast(String message) {
        super(new RowLayout(14));
        setOpaque(false);
        Panels.pad(this, 10, 16, 10, 16);
        JLabel label = Texts.body(message);
        label.setForeground(Theme.color("toastText"));
        add(label, RowLayout.GROW);
    }

    /**
     * Shows a message in place of the previous one.
     *
     * @param actionText name of the button, or null for no button
     */
    public static void show(JRootPane root, String message, String actionText, Runnable action) {
        hide(root);
        Toast toast = new Toast(message);
        if (actionText != null) {
            JButton button = Buttons.link(actionText, () -> {
                hide(root);
                action.run();
            });
            button.setFont(Theme.semibold(Theme.BODY));
            button.setForeground(Theme.color("toastAction"));
            toast.add(button);
        }
        JLayeredPane layers = root.getLayeredPane();
        root.putClientProperty(KEY, toast);
        layers.add(toast, JLayeredPane.DRAG_LAYER);
        toast.place(layers);
        layers.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                if (toast.getParent() == null) {
                    layers.removeComponentListener(this);
                } else {
                    toast.place(layers);
                }
            }
        });
        toast.getAccessibleContext().setAccessibleName(message);
        Timer timer = new Timer(VISIBLE_MILLISECONDS, event -> {
            if (root.getClientProperty(KEY) == toast) {
                hide(root);
            }
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void place(JComponent layers) {
        Dimension size = getPreferredSize();
        int width = Math.min(LONGEST, Math.min(size.width, layers.getWidth() - 40));
        setBounds((layers.getWidth() - width) / 2, layers.getHeight() - size.height - 24, width, size.height);
        validate();
        repaint();
    }

    private static void hide(JRootPane root) {
        if (root.getClientProperty(KEY) instanceof Toast toast && toast.getParent() != null) {
            JComponent layers = (JComponent) toast.getParent();
            layers.remove(toast);
            layers.repaint(toast.getBounds());
        }
        root.putClientProperty(KEY, null);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.color("toast"));
        g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
        g.dispose();
    }
}
