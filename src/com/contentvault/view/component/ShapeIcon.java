package com.contentvault.view.component;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

import javax.swing.Icon;

import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Label;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.view.theme.Theme;

/** Small icons that are drawn by code because they show a value, such as how far along an idea is. */
public final class ShapeIcon implements Icon {

    private final int size;
    private final Consumer<Graphics2D> painter;

    private ShapeIcon(int size, Consumer<Graphics2D> painter) {
        this.size = size;
        this.painter = painter;
    }

    @Override
    public int getIconWidth() { return size; }

    @Override
    public int getIconHeight() { return size; }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        painter.accept(g);
        g.dispose();
    }

    /** A circle that fills up as the idea moves towards Published. */
    public static Icon status(IdeaStatus status) {
        return new ShapeIcon(14, g -> {
            g.setColor(Theme.color(status));
            if (status == IdeaStatus.PUBLISHED || status == IdeaStatus.ARCHIVED) {
                g.fill(new Ellipse2D.Double(0.5, 0.5, 13, 13));
                g.setColor(Theme.color("content"));
                g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D mark = new Path2D.Double();
                if (status == IdeaStatus.PUBLISHED) {
                    mark.moveTo(4.2, 7.2);
                    mark.lineTo(6.3, 9.2);
                    mark.lineTo(9.9, 5.1);
                } else {
                    mark.moveTo(4.5, 7);
                    mark.lineTo(9.5, 7);
                }
                g.draw(mark);
                return;
            }
            float[] dashes = status == IdeaStatus.INBOX ? new float[] {2, 2.3f} : null;
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, dashes, 0));
            g.draw(new Ellipse2D.Double(1.3, 1.3, 11.4, 11.4));
            double share = switch (status) {
                case RESEARCHING -> 0.25;
                case DEVELOPING -> 0.5;
                case READY -> 0.75;
                case IN_PRODUCTION -> 0.9;
                default -> 0;
            };
            g.fill(new Arc2D.Double(3.5, 3.5, 7, 7, 90, -360 * share, Arc2D.PIE));
        });
    }

    /** Three bars, like a signal strength display. Urgent gets a filled square instead. */
    public static Icon priority(Priority priority) {
        return new ShapeIcon(14, g -> {
            Color strong = Theme.color("secondary");
            if (priority == Priority.URGENT) {
                g.setColor(Theme.color("IN_PRODUCTION"));
                g.fill(new RoundRectangle2D.Double(0.5, 0.5, 13, 13, 5, 5));
                g.setColor(Theme.color("content"));
                g.fill(new RoundRectangle2D.Double(6.1, 3, 1.8, 5, 1, 1));
                g.fill(new Ellipse2D.Double(6, 9.3, 2, 2));
                return;
            }
            for (int bar = 0; bar < 3; bar++) {
                boolean filled = bar < priority.ordinal();
                g.setColor(filled ? strong : Theme.fade(strong, 0.28));
                double height = priority == Priority.NONE ? 1.8 : 4 + bar * 3;
                double top = priority == Priority.NONE ? 6.1 : 12 - height;
                g.fill(new RoundRectangle2D.Double(1 + bar * 4.3, top, 3, height, 1.5, 1.5));
            }
        });
    }

    /** The platform's short name in a small box. */
    public static Icon platform(Platform platform) {
        return new ShapeIcon(18, g -> {
            g.setColor(Theme.color("hover"));
            g.fill(new RoundRectangle2D.Double(0, 1, 18, 16, 7, 7));
            g.setColor(Theme.color("secondary"));
            Font font = Theme.semibold(9);
            g.setFont(font);
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(platform.getCode(), (18 - metrics.stringWidth(platform.getCode())) / 2f, 12.4f);
        });
    }

    public static Icon dot(Color color) {
        return new ShapeIcon(10, g -> {
            g.setColor(color);
            g.fill(new Ellipse2D.Double(1, 1, 8, 8));
        });
    }

    public static Icon dot(Label label) {
        return dot(Theme.color(label.getColor()));
    }

    /** Draws another icon half see-through, for values that are not set. */
    public static Icon faded(Icon icon) {
        return new Icon() {
            @Override
            public int getIconWidth() { return icon.getIconWidth(); }

            @Override
            public int getIconHeight() { return icon.getIconHeight(); }

            @Override
            public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
                icon.paintIcon(component, g, x, y);
                g.dispose();
            }
        };
    }
}
