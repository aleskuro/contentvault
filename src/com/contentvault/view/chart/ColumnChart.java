package com.contentvault.view.chart;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.plaf.basic.BasicGraphicsUtils;

import com.contentvault.controller.DashboardController.Period;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Theme;

/** Ideas added and published per week or month, as pairs of columns. Shows the exact numbers under the mouse. */
public class ColumnChart extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int AXIS_WIDTH = 30;
    private static final int LABEL_HEIGHT = 24;
    private static final int WIDEST_COLUMN = 22;
    /** Space between the two columns of a pair. */
    private static final int GAP = 2;

    private final String periodName;
    private transient List<Period> periods = List.of();
    private int hovered = -1;

    /** @param periodName "Week of" or an empty text, shown before the period in the tooltip */
    public ColumnChart(String periodName) {
        this.periodName = periodName;
        setOpaque(false);
        Texts.smooth(this);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) { setHovered(periodAt(event.getX())); }

            @Override
            public void mouseExited(MouseEvent event) { setHovered(-1); }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    public void setPeriods(List<Period> newPeriods) {
        periods = newPeriods;
        StringBuilder text = new StringBuilder("Ideas added and published. ");
        for (Period period : periods) {
            text.append(period.label()).append(": ").append(period.added()).append(" added, ").append(period.published()).append(" published. ");
        }
        getAccessibleContext().setAccessibleName(text.toString());
        repaint();
    }

    private void setHovered(int index) {
        if (index != hovered) {
            hovered = index;
            repaint();
        }
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(300, 220); }

    private double bandWidth() { return (getWidth() - AXIS_WIDTH) / (double) Math.max(1, periods.size()); }

    private int periodAt(int x) {
        int index = (int) Math.floor((x - AXIS_WIDTH) / bandWidth());
        return x >= AXIS_WIDTH && index < periods.size() ? index : -1;
    }

    /** A round distance between grid lines, so that there are at most five. */
    static int stepFor(int highest) {
        int step = 1;
        int[] factors = {2, 5, 10};
        for (int power = 1; highest > step * 4; power *= 10) {
            for (int factor : factors) {
                step = factor * power;
                if (highest <= step * 4) {
                    break;
                }
            }
        }
        return step;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setFont(Theme.font(Theme.TINY));
        int highest = periods.stream().mapToInt(period -> Math.max(period.added(), period.published())).max().orElse(0);
        int step = stepFor(highest);
        int top = step * Math.max(1, (int) Math.ceil(highest / (double) step));
        int base = getHeight() - LABEL_HEIGHT;
        double unit = (base - 10) / (double) top;

        paintGrid(g, step, top, base, unit);
        double band = bandWidth();
        double column = Math.min(WIDEST_COLUMN, (band * 0.62 - GAP) / 2);
        for (int i = 0; i < periods.size(); i++) {
            Period period = periods.get(i);
            double left = AXIS_WIDTH + i * band;
            if (i == hovered) {
                g.setColor(Theme.color("hover"));
                g.fill(new RoundRectangle2D.Double(left + 1, 4, band - 2, base - 4, 8, 8));
            }
            double start = left + (band - 2 * column - GAP) / 2;
            paintColumn(g, start, base, column, period.added() * unit, Theme.color("chartAdded"));
            paintColumn(g, start + column + GAP, base, column, period.published() * unit, Theme.color("chartPublished"));
            boolean last = i == periods.size() - 1;
            g.setFont(last ? Theme.semibold(Theme.TINY) : Theme.font(Theme.TINY));
            paintCentred(g, period.label(), left + band / 2, base + 16, Theme.color(last ? "text" : "muted"));
        }
        if (hovered >= 0 && hovered < periods.size()) {
            paintTooltip(g, periods.get(hovered), AXIS_WIDTH + (hovered + 0.5) * band);
        }
        g.dispose();
    }

    private void paintGrid(Graphics2D g, int step, int top, int base, double unit) {
        for (int value = 0; value <= top; value += step) {
            int y = (int) Math.round(base - value * unit);
            g.setColor(Theme.color("line"));
            g.fillRect(AXIS_WIDTH, y, getWidth() - AXIS_WIDTH, 1);
            g.setColor(Theme.color("muted"));
            String text = String.valueOf(value);
            BasicGraphicsUtils.drawString(this, g, text, AXIS_WIDTH - 8f - g.getFontMetrics().stringWidth(text), y + 4f);
        }
    }

    /** Round at the top, flat on the base line. */
    private static void paintColumn(Graphics2D g, double x, double base, double width, double height, Color color) {
        if (height <= 0) {
            return;
        }
        double round = Math.min(4, Math.min(height, width / 2));
        double top = base - height;
        Path2D shape = new Path2D.Double();
        shape.moveTo(x, base);
        shape.lineTo(x, top + round);
        shape.quadTo(x, top, x + round, top);
        shape.lineTo(x + width - round, top);
        shape.quadTo(x + width, top, x + width, top + round);
        shape.lineTo(x + width, base);
        shape.closePath();
        g.setColor(color);
        g.fill(shape);
    }

    private void paintCentred(Graphics2D g, String text, double centre, int y, Color color) {
        g.setColor(color);
        BasicGraphicsUtils.drawString(this, g, text, (float) (centre - g.getFontMetrics().stringWidth(text) / 2.0), y);
    }

    private void paintTooltip(Graphics2D g, Period period, double centre) {
        String title = (periodName + " " + period.label()).trim();
        String[] names = {"Added", "Published"};
        int[] values = {period.added(), period.published()};
        Color[] colors = {Theme.color("chartAdded"), Theme.color("chartPublished")};
        g.setFont(Theme.font(Theme.SMALL));
        FontMetrics metrics = g.getFontMetrics();
        int width = Math.max(metrics.stringWidth(title), 96) + 24;
        int height = 66;
        int x = (int) Math.max(AXIS_WIDTH, Math.min(getWidth() - width - 1, centre - width / 2.0));
        RoundRectangle2D box = new RoundRectangle2D.Double(x + 0.5, 4.5, width, height, 12, 12);
        g.setColor(Theme.color("card"));
        g.fill(box);
        g.setColor(Theme.color("checkLine"));
        g.draw(box);
        g.setColor(Theme.color("text"));
        g.setFont(Theme.semibold(Theme.SMALL));
        BasicGraphicsUtils.drawString(this, g, title, x + 12f, 22);
        for (int i = 0; i < names.length; i++) {
            int y = 40 + i * 18;
            g.setColor(colors[i]);
            g.fillRoundRect(x + 12, y - 8, 8, 8, 3, 3);
            g.setFont(Theme.font(Theme.SMALL));
            g.setColor(Theme.color("secondary"));
            BasicGraphicsUtils.drawString(this, g, names[i], x + 26f, y);
            g.setFont(Theme.semibold(Theme.SMALL));
            g.setColor(Theme.color("text"));
            String value = String.valueOf(values[i]);
            BasicGraphicsUtils.drawString(this, g, value, x + width - 12f - g.getFontMetrics().stringWidth(value), y);
        }
    }
}
