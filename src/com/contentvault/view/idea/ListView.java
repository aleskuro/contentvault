package com.contentvault.view.idea;

import java.util.List;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import com.contentvault.model.Idea;
import com.contentvault.model.Tag;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Chip;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;

/** Ideas as compact lines, for reading many titles quickly. */
public class ListView implements IdeaView {

    private static final int MOST_TAGS = 2;

    private final MainFrame window;
    private final Selection selection;
    private final JPanel rows = Panels.pad(Panels.column(0), 8, 14, 20, 14);
    private final JScrollPane scroll = Panels.scroll(rows);
    private List<Idea> shown = List.of();

    public ListView(MainFrame window, Selection selection) {
        this.window = window;
        this.selection = selection;
    }

    @Override
    public JComponent getComponent() { return scroll; }

    @Override
    public Idea getFocused() { return IdeaView.findFocused(rows, shown); }

    @Override
    public void show(List<Idea> ideas) {
        shown = ideas;
        rows.removeAll();
        for (Idea idea : ideas) {
            rows.add(createRow(idea));
        }
        scroll.revalidate();
        scroll.repaint();
    }

    private VaultRow createRow(Idea idea) {
        VaultRow row = new VaultRow(idea.getKey() + " " + idea.getTitle(), () -> window.openIdea(idea));
        Fields.onOwnKey(row, "SPACE", () -> selection.toggle(idea));
        row.setSelected(selection.contains(idea));
        row.setComponentPopupMenu(IdeaMenu.create(window, idea));
        row.add(selection.checkBoxFor(idea));
        row.add(new JLabel(ShapeIcon.priority(idea.getPriority())));
        JLabel key = Texts.muted(idea.getKey());
        key.setPreferredSize(new java.awt.Dimension(48, key.getPreferredSize().height));
        row.add(key);
        row.add(new JLabel(ShapeIcon.status(idea.getStatus())));
        row.add(Texts.body(idea.getTitle()), RowLayout.GROW);
        for (Tag tag : idea.getTags().subList(0, Math.min(MOST_TAGS, idea.getTags().size()))) {
            row.add(Chip.of(tag));
        }
        if (idea.getCategory() != null) {
            row.add(Chip.of(idea.getCategory()));
        }
        if (idea.getPlatform() != null) {
            row.add(new JLabel(ShapeIcon.platform(idea.getPlatform())));
        }
        JLabel date = IdeaCard.dateLabel(idea);
        if (date != null) {
            row.add(date);
        }
        return row;
    }
}
