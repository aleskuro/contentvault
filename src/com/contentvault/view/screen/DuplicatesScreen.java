package com.contentvault.view.screen;

import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;

/** Groups of ideas with nearly the same title, so that extra copies can be cleaned up. */
public class DuplicatesScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final JPanel groups = Panels.pad(Panels.column(14), 20, 24, 24, 24);

    public DuplicatesScreen(MainFrame window) {
        super(window, "Possible duplicates");
        setContent(Panels.scroll(groups));
    }

    @Override
    protected void update() {
        List<List<Idea>> found = app.ideas().findDuplicates();
        setNote(found.size() == 1 ? "1 group" : found.size() + " groups");
        groups.removeAll();
        if (found.isEmpty()) {
            groups.add(new EmptyState("circle-check", "No duplicates found", "Every active idea has a title of its own."));
        }
        for (List<Idea> group : found) {
            JPanel rows = Panels.column(0);
            for (Idea idea : group) {
                VaultRow row = new VaultRow(idea.getTitle(), () -> window.openIdea(idea));
                row.add(new JLabel(ShapeIcon.status(idea.getStatus())));
                row.add(Texts.muted(idea.getKey()));
                row.add(Texts.body(idea.getTitle()), RowLayout.GROW);
                row.add(Texts.muted("Added " + Dates.inSentence(Dates.ago(idea.getCreatedAt()))));
                if (canEdit()) {
                    row.add(Buttons.icon("trash-2", "Move " + idea.getKey() + " to the trash", () -> window.moveToTrash(List.of(idea))));
                }
                rows.add(row);
            }
            groups.add(Panels.pad(new Card(new ColumnLayout(0), rows), 6, 6, 6, 6));
        }
        revalidate();
        repaint();
    }
}
