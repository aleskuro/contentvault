package com.contentvault.view.idea;

import java.util.List;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JPanel;

import com.contentvault.controller.IdeaController.SimilarIdea;
import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** A warning that ideas with nearly the same title exist already. Hidden when there are none. */
public class SimilarNotice extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int SHORTEST_TITLE = 5;

    private final transient MainFrame window;
    private final transient Consumer<Idea> open;

    /** @param open what clicking a similar idea does */
    public SimilarNotice(MainFrame window, Consumer<Idea> open) {
        super(new ColumnLayout(0));
        this.window = window;
        this.open = open;
        setOpaque(false);
        setVisible(false);
    }

    /** @param except the idea being edited, which should not warn about itself */
    public void check(String title, Idea except) {
        List<SimilarIdea> similar = title.trim().length() < SHORTEST_TITLE ? List.of()
                : window.getApp().ideas().findSimilar(title, except);
        removeAll();
        setVisible(!similar.isEmpty());
        if (!similar.isEmpty()) {
            JPanel rows = Panels.column(3, Texts.withIcon(Texts.strong("You may have this already"),
                    Icons.get("copy", 14, Theme.color("warning"))));
            for (SimilarIdea match : similar) {
                Idea idea = match.idea();
                JButton link = Buttons.link(idea.getKey() + "  " + idea.getTitle() + "  (" + idea.getStatus().getLabel() + ")",
                        () -> open.accept(idea));
                link.setHorizontalAlignment(JButton.LEFT);
                rows.add(link);
            }
            Card card = new Card(new ColumnLayout(0), rows);
            add(card.colors(Theme.color("warningSoft"), Theme.color("warningSoft")));
        }
        revalidate();
        repaint();
    }
}
