package com.contentvault.view.idea;

import java.util.List;
import java.util.function.Function;

import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;

/** A short list of ideas, one line each, as used on the home screen and the dashboard. */
public final class IdeaRows {

    private IdeaRows() {
    }

    /**
     * @param detail text at the end of each line
     * @param empty  what to say when there are no ideas
     */
    public static JPanel of(MainFrame window, List<Idea> ideas, Function<Idea, String> detail, String empty) {
        JPanel rows = Panels.column(0);
        if (ideas.isEmpty()) {
            rows.add(Panels.pad(Texts.muted(empty), 10, 10, 10, 10));
        }
        for (Idea idea : ideas) {
            VaultRow row = new VaultRow(idea.getTitle(), () -> window.openIdea(idea));
            row.add(new JLabel(ShapeIcon.status(idea.getStatus())));
            row.add(Texts.body(idea.getTitle()), RowLayout.GROW);
            row.add(Texts.muted(detail.apply(idea)));
            rows.add(row);
        }
        return rows;
    }
}
