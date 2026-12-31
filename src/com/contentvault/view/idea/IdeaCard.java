package com.contentvault.view.idea;

import java.time.LocalDate;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Idea;
import com.contentvault.model.Priority;
import com.contentvault.model.Tag;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.Chip;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** One idea as a card, for the board, the grid and the home screen. */
public class IdeaCard extends Card {

    private static final long serialVersionUID = 1L;
    private static final int MOST_TAGS = 2;

    private final transient Idea idea;

    /**
     * @param withDescription shows the start of the description
     * @param selection       check box to show in the corner, or null
     */
    public IdeaCard(Idea idea, boolean withDescription, JCheckBox selection, Runnable open) {
        super(new ColumnLayout(8));
        this.idea = idea;
        Panels.pad(this, 11, 13, 11, 13);

        JPanel top = Panels.with(new RowLayout(7));
        JLabel status = Texts.withIcon(Texts.muted(idea.getKey()), ShapeIcon.status(idea.getStatus()));
        top.add(status, RowLayout.GROW);
        if (idea.getPriority() != Priority.NONE) {
            top.add(new JLabel(ShapeIcon.priority(idea.getPriority())));
        }
        if (selection != null) {
            top.add(selection);
        }
        add(top);
        add(new WrappedText(idea.getTitle(), Theme.semibold(Theme.BODY), Theme.color("text"), 3));
        if (withDescription && !idea.getDescription().isBlank()) {
            add(new WrappedText(idea.getDescription(), Theme.font(Theme.SMALL), Theme.color("muted"), 2));
        }
        JPanel details = Panels.wrap(5);
        addDetails(details);
        if (details.getComponentCount() > 0) {
            add(details);
        }
        onClick(idea.getKey() + " " + idea.getTitle(), open);
        getAccessibleContext().setAccessibleDescription(idea.getStatus().getLabel());
    }

    private void addDetails(JPanel details) {
        if (idea.getPlatform() != null) {
            details.add(new Chip(idea.getPlatform().getLabel(), null));
        }
        if (idea.getCategory() != null) {
            details.add(Chip.of(idea.getCategory()));
        }
        for (Tag tag : idea.getTags().subList(0, Math.min(MOST_TAGS, idea.getTags().size()))) {
            details.add(Chip.of(tag));
        }
        if (idea.getTags().size() > MOST_TAGS) {
            details.add(new Chip("+" + (idea.getTags().size() - MOST_TAGS), null));
        }
        JLabel date = dateLabel(idea);
        if (date != null) {
            details.add(Panels.pad(date, 3, 2, 2, 0));
        }
    }

    /** The date that matters now: a missed or coming deadline, or else the publication date. Null if there is none. */
    public static JLabel dateLabel(Idea idea) {
        boolean open = idea.getStatus().isOpen();
        if (open && idea.getDueDate() != null) {
            boolean overdue = idea.isOverdue(LocalDate.now());
            JLabel label = Texts.muted((overdue ? "Overdue: " : "Due ") + Dates.inSentence(Dates.day(idea.getDueDate())));
            label.setForeground(Theme.color(overdue ? "danger" : "muted"));
            return Texts.withIcon(label, Icons.get("clock", 12));
        }
        if (idea.getPublishDate() != null) {
            return Texts.withIcon(Texts.muted(Dates.day(idea.getPublishDate())), Icons.get("calendar", 12));
        }
        return null;
    }

    public Idea getIdea() { return idea; }
}
