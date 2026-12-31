package com.contentvault.view.idea;

import java.util.List;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.TileLayout;

/** Ideas as cards in columns. */
public class GridView implements IdeaView {

    private final MainFrame window;
    private final Selection selection;
    private final JPanel cards = Panels.pad(Panels.with(new TileLayout(250, 6, 12)), 16, 24, 24, 24);
    private final JScrollPane scroll = Panels.scroll(cards);
    private List<Idea> shown = List.of();

    public GridView(MainFrame window, Selection selection) {
        this.window = window;
        this.selection = selection;
    }

    @Override
    public JComponent getComponent() { return scroll; }

    @Override
    public Idea getFocused() { return IdeaView.findFocused(cards, shown); }

    @Override
    public void show(List<Idea> ideas) {
        shown = ideas;
        cards.removeAll();
        for (Idea idea : ideas) {
            IdeaCard card = new IdeaCard(idea, true, selection.checkBoxFor(idea), () -> window.openIdea(idea));
            Fields.onOwnKey(card, "SPACE", () -> selection.toggle(idea));
            card.setSelected(selection.contains(idea));
            card.setComponentPopupMenu(IdeaMenu.create(window, idea));
            cards.add(card);
        }
        scroll.revalidate();
        scroll.repaint();
    }
}
