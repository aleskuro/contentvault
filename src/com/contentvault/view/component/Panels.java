package com.contentvault.view.component;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;

import com.contentvault.view.theme.Theme;

/** Short ways to create see-through panels with one of our layouts. */
public final class Panels {

    private Panels() {
    }

    public static JPanel with(LayoutManager layout, Component... children) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        for (Component child : children) {
            panel.add(child);
        }
        return panel;
    }

    /** From top to bottom. */
    public static JPanel column(int gap, Component... children) {
        return with(new ColumnLayout(gap), children);
    }

    /** From left to right. */
    public static JPanel row(int gap, Component... children) {
        return with(new RowLayout(gap), children);
    }

    /** One component on the left and one on the right, with the space between them. */
    public static JPanel sides(Component left, Component right) {
        JPanel panel = with(new RowLayout(12));
        panel.add(left, RowLayout.GROW);
        panel.add(right);
        return panel;
    }

    public static JPanel wrap(int gap, Component... children) {
        return with(new WrapLayout(gap, gap), children);
    }

    /** Adds space around a component. */
    public static <T extends JComponent> T pad(T component, int top, int left, int bottom, int right) {
        component.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
        return component;
    }

    /** Adds space and a hairline on the given sides (1 or 0 each). */
    public static <T extends JComponent> T line(T component, int top, int left, int bottom, int right) {
        component.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(top, left, bottom, right, Theme.color("line")), component.getBorder()));
        return component;
    }

    /** Scrolls a component up and down. Its width follows the window. */
    public static JScrollPane scroll(Component content) {
        JScrollPane pane = new JScrollPane(new Page(content), JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.getVerticalScrollBar().setUnitIncrement(20);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        return pane;
    }

    /** Keeps scrolled content exactly as wide as the visible area. */
    private static final class Page extends JPanel implements Scrollable {

        private static final long serialVersionUID = 1L;

        Page(Component content) {
            super(new BorderLayout());
            setOpaque(false);
            add(content, BorderLayout.NORTH);
            if (content instanceof JComponent component) {
                setTransferHandler(component.getTransferHandler()); // Files can also be dropped below a short page.
            }
        }

        @Override
        public Dimension getPreferredSize() {
            Component content = getComponent(0);
            if (getParent() instanceof JViewport viewport && viewport.getWidth() > 0) {
                int height = FlowingLayout.heightFor(content, viewport.getWidth());
                return new Dimension(viewport.getWidth(), height);
            }
            return content.getPreferredSize();
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 20; }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(20, visible.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() { return true; }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
