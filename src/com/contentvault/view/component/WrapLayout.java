package com.contentvault.view.component;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.List;

/** Places components side by side and continues on the next line when a line is full. */
public class WrapLayout extends FlowingLayout {

    private final int horizontalGap;
    private final int verticalGap;

    public WrapLayout(int horizontalGap, int verticalGap) {
        this.horizontalGap = horizontalGap;
        this.verticalGap = verticalGap;
    }

    @Override
    protected int arrange(List<Component> components, Rectangle area, boolean apply) {
        int x = 0;
        int y = 0;
        int lineHeight = 0;
        for (Component component : components) {
            Dimension size = component.getPreferredSize();
            int width = Math.min(size.width, area.width);
            if (x > 0 && x + width > area.width) {
                x = 0;
                y += lineHeight + verticalGap;
                lineHeight = 0;
            }
            if (apply) {
                component.setBounds(area.x + x, area.y + y, width, size.height);
            }
            x += width + horizontalGap;
            lineHeight = Math.max(lineHeight, size.height);
        }
        return y + lineHeight;
    }

    @Override
    protected int naturalWidth(List<Component> components) {
        int width = horizontalGap * Math.max(0, components.size() - 1);
        for (Component component : components) {
            width += component.getPreferredSize().width;
        }
        return width;
    }
}
