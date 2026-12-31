package com.contentvault.view.component;

import java.awt.Component;
import java.awt.Rectangle;
import java.util.List;

/** Equal columns that follow the window: as many as fit, never narrower than the minimum. */
public class TileLayout extends FlowingLayout {

    private final int minimumWidth;
    private final int maximumColumns;
    private final int gap;

    public TileLayout(int minimumWidth, int maximumColumns, int gap) {
        this.minimumWidth = minimumWidth;
        this.maximumColumns = maximumColumns;
        this.gap = gap;
    }

    @Override
    protected int arrange(List<Component> components, Rectangle area, boolean apply) {
        int columns = columnsFor(components.size(), Math.max(1, Math.min(maximumColumns, (area.width + gap) / (minimumWidth + gap))));
        int width = (area.width - gap * (columns - 1)) / columns;
        int y = area.y;
        for (int start = 0; start < components.size(); start += columns) {
            List<Component> row = components.subList(start, Math.min(start + columns, components.size()));
            int height = 0;
            for (Component component : row) {
                height = Math.max(height, heightFor(component, width));
            }
            if (apply) {
                for (int i = 0; i < row.size(); i++) {
                    row.get(i).setBounds(area.x + i * (width + gap), y, width, height);
                }
            }
            y += height + gap;
        }
        return components.isEmpty() ? 0 : y - gap - area.y;
    }

    /** @param fitting how many columns have room */
    protected int columnsFor(int count, int fitting) { return fitting; }

    @Override
    protected int naturalWidth(List<Component> components) {
        return minimumWidth * 2 + gap;
    }
}
