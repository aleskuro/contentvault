package com.contentvault.view.component;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Parent of our layouts. Swing normally asks for a height before the width is
 * known, which breaks wrapped text. These layouts decide the width first and
 * then ask each component how high it needs to be.
 */
public abstract class FlowingLayout implements LayoutManager2 {

    /**
     * Works out where the components go.
     *
     * @param area  the space inside the borders. Its height is not known yet.
     * @param apply true to really move the components, false to only measure
     * @return the height they need
     */
    protected abstract int arrange(List<Component> components, Rectangle area, boolean apply);

    protected abstract int naturalWidth(List<Component> components);

    /** The height a component needs when it is this wide. */
    public static int heightFor(Component component, int width) {
        if (component.getWidth() != width) {
            component.setSize(width, component.getHeight());
        }
        return component.getPreferredSize().height;
    }

    private static List<Component> visible(Container parent) {
        List<Component> components = new ArrayList<>();
        for (Component component : parent.getComponents()) {
            if (component.isVisible()) {
                components.add(component);
            }
        }
        return components;
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        synchronized (parent.getTreeLock()) {
            Insets insets = parent.getInsets();
            int sides = insets.left + insets.right;
            List<Component> components = visible(parent);
            int width = parent.getWidth() > sides ? parent.getWidth() - sides : naturalWidth(components);
            int height = arrange(components, new Rectangle(insets.left, insets.top, width, 0), false);
            return new Dimension(naturalWidth(components) + sides, height + insets.top + insets.bottom);
        }
    }

    @Override
    public void layoutContainer(Container parent) {
        synchronized (parent.getTreeLock()) {
            Insets insets = parent.getInsets();
            Rectangle area = new Rectangle(insets.left, insets.top, parent.getWidth() - insets.left - insets.right,
                    parent.getHeight() - insets.top - insets.bottom);
            arrange(visible(parent), area, true);
        }
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return new Dimension(0, 0);
    }

    @Override
    public Dimension maximumLayoutSize(Container parent) {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    @Override
    public void addLayoutComponent(Component component, Object constraint) { }

    @Override
    public void addLayoutComponent(String name, Component component) { }

    @Override
    public void removeLayoutComponent(Component component) { }

    @Override
    public float getLayoutAlignmentX(Container parent) { return 0; }

    @Override
    public float getLayoutAlignmentY(Container parent) { return 0; }

    @Override
    public void invalidateLayout(Container parent) { }
}
