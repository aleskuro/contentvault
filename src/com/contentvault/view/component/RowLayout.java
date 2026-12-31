package com.contentvault.view.component;

import java.awt.Component;
import java.awt.Rectangle;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Places components from left to right. Components added with {@link #GROW}
 * share the space that is left, and are also the first to shrink.
 */
public class RowLayout extends FlowingLayout {

    public static final String GROW = "grow";

    private final int gap;
    private final boolean alignTop;
    private final Set<Component> growing = new HashSet<>();

    /** Components are centred vertically. */
    public RowLayout(int gap) {
        this(gap, false);
    }

    public RowLayout(int gap, boolean alignTop) {
        this.gap = gap;
        this.alignTop = alignTop;
    }

    @Override
    public void addLayoutComponent(Component component, Object constraint) {
        if (GROW.equals(constraint)) {
            growing.add(component);
        }
    }

    @Override
    public void removeLayoutComponent(Component component) {
        growing.remove(component);
    }

    @Override
    protected int arrange(List<Component> components, Rectangle area, boolean apply) {
        int[] widths = widths(components, area.width);
        int rowHeight = 0;
        int[] heights = new int[widths.length];
        for (int i = 0; i < widths.length; i++) {
            heights[i] = heightFor(components.get(i), widths[i]);
            rowHeight = Math.max(rowHeight, heights[i]);
        }
        if (apply) {
            int x = area.x;
            int available = Math.max(rowHeight, area.height);
            for (int i = 0; i < widths.length; i++) {
                int y = alignTop ? area.y : area.y + (available - heights[i]) / 2;
                components.get(i).setBounds(x, y, widths[i], heights[i]);
                x += widths[i] + gap;
            }
        }
        return rowHeight;
    }

    private int[] widths(List<Component> components, int total) {
        int[] widths = new int[components.size()];
        int used = gap * Math.max(0, components.size() - 1);
        int growers = 0;
        for (int i = 0; i < widths.length; i++) {
            Component component = components.get(i);
            if (growing.contains(component)) {
                growers++;
            } else {
                widths[i] = component.getPreferredSize().width;
                used += widths[i];
            }
        }
        int left = total - used;
        for (int i = 0; i < widths.length && growers > 0; i++) {
            if (growing.contains(components.get(i))) {
                widths[i] = Math.max(0, left / growers);
                left -= widths[i];
                growers--;
            }
        }
        // Still too wide: take the missing space from the end.
        for (int i = widths.length - 1; i >= 0 && left < 0; i--) {
            int cut = Math.min(widths[i], -left);
            widths[i] -= cut;
            left += cut;
        }
        return widths;
    }

    @Override
    protected int naturalWidth(List<Component> components) {
        int width = gap * Math.max(0, components.size() - 1);
        for (Component component : components) {
            width += component.getPreferredSize().width;
        }
        return width;
    }
}
