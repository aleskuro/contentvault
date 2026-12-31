package com.contentvault.view.component;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicGraphicsUtils;

import com.contentvault.view.theme.Theme;

/** Text that continues on the next line, up to a number of lines. The rest is cut off with an ellipsis. */
public class WrappedText extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final int NATURAL_WIDTH = 320;

    private String text;
    private final int maximumLines;

    public WrappedText(String text, Font font, Color color, int maximumLines) {
        this.text = text;
        this.maximumLines = maximumLines;
        setFont(font);
        setForeground(color);
        // Components without a look and feel do not get smooth text by themselves.
        Texts.smooth(this);
    }

    public static WrappedText body(String text) {
        return new WrappedText(text, Theme.font(Theme.BODY), Theme.color("secondary"), Integer.MAX_VALUE);
    }

    public static WrappedText muted(String text) {
        return new WrappedText(text, Theme.font(Theme.SMALL), Theme.color("muted"), Integer.MAX_VALUE);
    }

    public void setText(String text) {
        this.text = text;
        revalidate();
        repaint();
    }

    public String getText() { return text; }

    /** Splits text into lines that fit. Words that are too long on their own are broken up. */
    static List<String> wrap(String text, FontMetrics metrics, int width, int maximumLines) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            String line = "";
            for (String word : paragraph.trim().split(" +")) {
                String longer = line.isEmpty() ? word : line + " " + word;
                if (metrics.stringWidth(longer) <= width) {
                    line = longer;
                    continue;
                }
                if (!line.isEmpty()) {
                    lines.add(line);
                }
                while (metrics.stringWidth(word) > width && word.length() > 1) {
                    int fit = 1;
                    while (metrics.stringWidth(word.substring(0, fit + 1)) <= width) {
                        fit++;
                    }
                    lines.add(word.substring(0, fit));
                    word = word.substring(fit);
                }
                line = word;
            }
            lines.add(line);
            if (lines.size() > maximumLines) {
                break; // Enough to know that the text is too long.
            }
        }
        if (lines.size() > maximumLines) {
            lines = new ArrayList<>(lines.subList(0, maximumLines));
            String last = lines.get(maximumLines - 1);
            while (!last.isEmpty() && metrics.stringWidth(last + "…") > width) {
                last = last.substring(0, last.length() - 1);
            }
            lines.set(maximumLines - 1, last.stripTrailing() + "…");
        }
        return lines;
    }

    private List<String> lines(int width) {
        return text.isEmpty() ? List.of() : wrap(text, getFontMetrics(getFont()), Math.max(1, width), maximumLines);
    }

    private int lineHeight() {
        return Math.round(getFont().getSize2D() * 1.45f);
    }

    @Override
    public Dimension getPreferredSize() {
        Insets insets = getInsets();
        int sides = insets.left + insets.right;
        FontMetrics metrics = getFontMetrics(getFont());
        int natural = 0;
        for (String paragraph : text.split("\n", -1)) {
            natural = Math.max(natural, metrics.stringWidth(paragraph) + 1);
        }
        int width = getWidth() > sides ? getWidth() - sides : Math.min(NATURAL_WIDTH, natural);
        return new Dimension(Math.min(NATURAL_WIDTH, natural) + sides, lines(width).size() * lineHeight() + insets.top + insets.bottom);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Insets insets = getInsets();
        FontMetrics metrics = getFontMetrics(getFont());
        graphics.setFont(getFont());
        graphics.setColor(getForeground());
        int y = insets.top + (lineHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        for (String line : lines(getWidth() - insets.left - insets.right)) {
            BasicGraphicsUtils.drawString(this, (Graphics2D) graphics, line, insets.left, y);
            y += lineHeight();
        }
    }

    @Override
    public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                private static final long serialVersionUID = 1L;

                @Override
                public String getAccessibleName() { return text; }

                @Override
                public AccessibleRole getAccessibleRole() { return AccessibleRole.LABEL; }
            };
        }
        return accessibleContext;
    }
}
