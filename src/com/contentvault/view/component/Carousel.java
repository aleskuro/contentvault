package com.contentvault.view.component;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** A row of cards that shows as many as fit, with arrows to move through the rest. */
public class Carousel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int GAP = 12;

    private final int cardWidth;
    private final JButton previous = Buttons.icon("chevron-left", "Show newer", () -> move(-1));
    private final JButton next = Buttons.icon("chevron-right", "Show older", () -> move(1));
    private List<? extends JComponent> cards = List.of();
    private int first;
    private int shown;

    public Carousel(int cardWidth) {
        super(new TileLayout(cardWidth, Integer.MAX_VALUE, GAP));
        this.cardWidth = cardWidth;
        setOpaque(false);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                if (columns() != shown) {
                    fill();
                }
            }
        });
    }

    /** The two arrows, to place wherever the page wants them. */
    public JPanel getArrows() {
        return Panels.row(2, previous, next);
    }

    public void setCards(List<? extends JComponent> newCards) {
        cards = newCards;
        fill();
    }

    private int columns() {
        return Math.max(1, (getWidth() + GAP) / (cardWidth + GAP));
    }

    private void move(int step) {
        first += step;
        fill();
    }

    private void fill() {
        shown = columns();
        first = Math.max(0, Math.min(first, cards.size() - shown));
        removeAll();
        for (int i = first; i < Math.min(cards.size(), first + shown); i++) {
            add(cards.get(i));
        }
        for (int i = cards.size(); i < shown; i++) {
            add(Panels.row(0)); // Keeps a few cards from stretching over the whole width.
        }
        previous.setEnabled(first > 0);
        next.setEnabled(first + shown < cards.size());
        revalidate();
        repaint();
    }
}
