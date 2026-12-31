package com.contentvault.view.screen;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.calendar.CalendarPanel;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.idea.FilterBar;
import com.contentvault.view.idea.FilterBar.Kind;
import com.contentvault.view.idea.IdeaMenu;

/** The publication plan, with the ideas that still need a date beside it. */
public class CalendarScreen extends Screen {

    private static final long serialVersionUID = 1L;
    private static final int SIDE_WIDTH = 236;
    private static final int LIMIT = 100;

    private final transient IdeaFilter filter = new IdeaFilter();
    private final FilterBar filters;
    private final JCheckBox deadlines = new JCheckBox("Deadlines", true);
    private final CalendarPanel calendar;
    private final JPanel waiting = Panels.pad(Panels.column(0), 14, 8, 16, 8);

    public CalendarScreen(MainFrame window) {
        super(window, "Content Calendar");
        calendar = new CalendarPanel(window);
        filters = new FilterBar(window, filter, EnumSet.of(Kind.PLATFORM, Kind.CATEGORY, Kind.CAMPAIGN, Kind.STATUS), EnumSet.noneOf(Kind.class), this::refresh);
        deadlines.setOpaque(false);
        deadlines.addActionListener(event -> refresh());
        if (canEdit()) {
            addAction(Buttons.primary("Add to calendar", "calendar-plus", () -> calendar.addEntry(LocalDate.now())));
        }
        JPanel toolbar = Panels.with(new RowLayout(8));
        toolbar.add(filters, RowLayout.GROW);
        toolbar.add(deadlines);
        Panels.pad(toolbar, 8, 24, 10, 24);
        Panels.line(toolbar, 0, 0, 1, 0);

        JPanel side = Panels.line(Panels.with(new BorderLayout(), Panels.scroll(waiting)), 0, 1, 0, 0);
        side.setPreferredSize(new Dimension(SIDE_WIDTH, 0));
        JPanel content = Panels.with(new BorderLayout());
        content.add(toolbar, BorderLayout.NORTH);
        content.add(calendar, BorderLayout.CENTER);
        content.add(side, BorderLayout.EAST);
        setContent(content);
    }

    @Override
    protected void update() {
        filters.rebuild();
        calendar.show(filter, deadlines.isSelected());
        List<Idea> ideas = app.calendar().getUnscheduled().stream().filter(filter::matches).toList();
        waiting.removeAll();
        waiting.add(Panels.pad(Panels.column(2, Texts.strong("Without a date"),
                WrappedText.muted(ideas.isEmpty() ? "Every open idea has a publication date." : "Drag an idea to a day to schedule it.")), 0, 10, 6, 6));
        for (Idea idea : ideas.subList(0, Math.min(LIMIT, ideas.size()))) {
            VaultRow row = new VaultRow(idea.getTitle(), () -> window.openIdea(idea));
            row.setLayout(new RowLayout(8, true));
            row.setComponentPopupMenu(IdeaMenu.create(window, idea));
            row.add(Panels.pad(new JLabel(ShapeIcon.status(idea.getStatus())), 2, 0, 0, 0));
            row.add(WrappedText.body(idea.getTitle()), RowLayout.GROW);
            if (canEdit()) {
                calendar.installScheduling(row, idea);
            }
            waiting.add(row);
        }
        if (ideas.size() > LIMIT) {
            waiting.add(Panels.pad(WrappedText.muted((ideas.size() - LIMIT) + " more. Use the filters to find them."), 6, 10, 6, 6));
        }
        revalidate();
        repaint();
    }
}
