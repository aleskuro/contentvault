package com.contentvault.view.chart;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

import com.contentvault.controller.DashboardController.Share;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.theme.Theme;

/** How the ideas are spread, as horizontal bars from most to least. A click opens the ideas behind a bar. */
public class BarList extends Card {

    private static final long serialVersionUID = 1L;
    private static final int LONGEST = 8;
    private static final int WIDEST_NAME = 132;

    /** @param open gets the platform, category or pillar of the bar that was clicked */
    public BarList(String title, List<Share> shares, String emptyText, Consumer<Object> open) {
        super(new ColumnLayout(0));
        Panels.pad(this, 12, 10, 10, 10);
        add(Panels.pad(Texts.heading(title), 0, 6, 8, 0));
        List<Share> shown = new ArrayList<>(shares.subList(0, Math.min(LONGEST, shares.size())));
        if (shares.size() > LONGEST) {
            shown.add(new Share(null, "Others", null, shares.subList(LONGEST, shares.size()).stream().mapToInt(Share::count).sum()));
        }
        int most = shown.stream().mapToInt(Share::count).max().orElse(0);
        int names = shown.stream().mapToInt(share -> nameOf(share).getPreferredSize().width).max().orElse(0);
        for (Share share : shown) {
            add(createRow(share, most, Math.min(WIDEST_NAME, names), open));
        }
        if (shares.isEmpty()) {
            add(Panels.pad(Texts.muted(emptyText), 6, 6, 6, 6));
        }
    }

    private static JLabel nameOf(Share share) {
        return share.key() == null ? Texts.muted(share.label()) : Texts.secondary(share.label());
    }

    private static VaultRow createRow(Share share, int most, int nameWidth, Consumer<Object> open) {
        VaultRow row = new VaultRow(share.label() + ": " + share.count(), share.key() == null ? null : () -> open.accept(share.key()));
        Panels.pad(row, 5, 6, 5, 6);
        row.setToolTipText(Texts.tip(share.label())); // On the row, because a tooltip on the name would catch its clicks.
        JLabel name = nameOf(share);
        name.setPreferredSize(new Dimension(nameWidth, name.getPreferredSize().height));
        JLabel count = Texts.strong(String.format("%,d", share.count()));
        count.setHorizontalAlignment(SwingConstants.RIGHT);
        count.setPreferredSize(new Dimension(Math.max(26, count.getPreferredSize().width), count.getPreferredSize().height));
        row.add(name);
        row.add(new Bar(share.count() / (double) most, share.key() == null), RowLayout.GROW);
        row.add(count);
        return row;
    }

    /** One bar. All bars have the same colour, because the length already says it all. */
    private static final class Bar extends JComponent {

        private static final long serialVersionUID = 1L;
        private final double share;
        private final boolean pale;

        /** @param pale for ideas without a value */
        Bar(double share, boolean pale) {
            this.share = share;
            this.pale = pale;
        }

        @Override
        public Dimension getPreferredSize() { return new Dimension(40, 10); }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = Math.max(4, (int) Math.round(getWidth() * share));
            g.setColor(Theme.color(pale ? "checkLine" : "chartAdded"));
            g.fillRoundRect(0, 0, width, getHeight(), 7, 7);
            g.fillRect(0, 0, Math.min(4, width / 2), getHeight()); // Flat where the bar starts.
            g.dispose();
        }
    }
}
