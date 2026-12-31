package com.contentvault.view.component;

import java.awt.Component;
import java.awt.Rectangle;
import java.util.List;

/** Stacks components from top to bottom, each as wide as the container. */
public class ColumnLayout extends FlowingLayout {

    private final int gap;

    public ColumnLayout(int gap) {
        this.gap = gap;
    }

    @Override
    protected int arrange(List<Component> components, Rectangle area, boolean apply) {
        int y = area.y;
        for (Component component : components) {
            int height = heightFor(component, area.width);
            if (apply) {
                component.setBounds(area.x, y, area.width, height);
            }
            y += height + gap;
        }
        return components.isEmpty() ? 0 : y - gap - area.y;
    }

    @Override
    protected int naturalWidth(List<Component> components) {
        int width = 0;
        for (Component component : components) {
            width = Math.max(width, component.getPreferredSize().width);
        }
        return width;
    }
}
