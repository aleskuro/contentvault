package com.contentvault.view.component;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.plaf.basic.BasicGraphicsUtils;

import com.formdev.flatlaf.util.UIScale;
import com.contentvault.view.theme.Theme;

/** One line of text in which the words someone searched for are marked. */
public class MatchText extends JPanel {

    private static final long serialVersionUID = 1L;

    private final String text;
    private final String lowerCase;
    private final transient List<String> words;

    /** @param words in lower case */
    public MatchText(String text, List<String> words, java.awt.Font font, java.awt.Color color) {
        this.text = text.replaceAll("\\s+", " ").trim();
        this.lowerCase = this.text.toLowerCase();
        this.words = words.stream().filter(word -> !word.isEmpty()).toList();
        setFont(font);
        setForeground(color);
        setOpaque(false);
        Texts.smooth(this);
        getAccessibleContext().setAccessibleName(this.text);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics metrics = getFontMetrics(getFont());
        return new Dimension(metrics.stringWidth(text) + UIScale.scale(2), metrics.getHeight());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(getFont());
        FontMetrics metrics = g.getFontMetrics();
        String shown = BasicGraphicsUtils.getClippedString(this, metrics, text, getWidth());
        // Lower case can have another length in a few languages. Then nothing is marked rather than the wrong letters.
        if (lowerCase.length() == text.length()) {
            g.setColor(Theme.color("textSelection"));
            for (String word : words) {
                for (int at = lowerCase.indexOf(word); at >= 0 && at + word.length() <= shown.length(); at = lowerCase.indexOf(word, at + word.length())) {
                    int start = metrics.stringWidth(text.substring(0, at));
                    g.fillRoundRect(start - 1, 0, metrics.stringWidth(text.substring(at, at + word.length())) + 2, metrics.getHeight(), 5, 5);
                }
            }
        }
        g.setColor(getForeground());
        BasicGraphicsUtils.drawString(this, g, shown, 0, metrics.getAscent());
        g.dispose();
    }
}
