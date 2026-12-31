package com.contentvault.view.screen;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.algorithm.MergeSort;
import com.contentvault.controller.DashboardController.Totals;
import com.contentvault.model.Category;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.chart.ActivityCard;
import com.contentvault.view.chart.BarList;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.StatStrip;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.TileLayout;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.IdeaDialog;
import com.contentvault.view.idea.IdeaMenu;
import com.contentvault.view.idea.IdeaRows;

/** All numbers of the workspace, always calculated from the current data, and the newest records to manage. */
public class DashboardScreen extends Screen {

    private static final long serialVersionUID = 1L;
    private static final int RECORDS = 10;
    private static final int LIST_LENGTH = 5;

    private final JPanel numbers = Panels.column(0);
    private final ActivityCard activity;
    private final JPanel pipeline = Panels.column(0);
    private final JPanel shares = Panels.with(new TileLayout(280, 3, 14));
    private final JPanel records = Panels.column(0);
    private final JPanel lists = Panels.with(new TileLayout(280, 3, 14));

    public DashboardScreen(MainFrame window) {
        super(window, "Dashboard");
        addAction(Buttons.primary("New idea", "plus", window::newIdea));
        activity = new ActivityCard(app.dashboard());
        JPanel middle = Panels.with(new WideAndNarrowLayout());
        middle.add(activity);
        middle.add(card("Workflow", pipeline));
        JPanel page = Panels.column(14, numbers, middle, records, shares, lists);
        Panels.pad(page, 20, 24, 28, 24);
        setContent(Panels.scroll(page));
    }

    /** The chart gets two thirds of the width. */
    private static final class WideAndNarrowLayout extends com.contentvault.view.component.FlowingLayout {

        private static final int GAP = 14;

        @Override
        protected int arrange(List<java.awt.Component> components, java.awt.Rectangle area, boolean apply) {
            int wide = (area.width - GAP) * 2 / 3;
            int narrow = area.width - GAP - wide;
            int height = Math.max(heightFor(components.get(0), wide), heightFor(components.get(1), narrow));
            if (apply) {
                components.get(0).setBounds(area.x, area.y, wide, height);
                components.get(1).setBounds(area.x + wide + GAP, area.y, narrow, height);
            }
            return height;
        }

        @Override
        protected int naturalWidth(List<java.awt.Component> components) { return 700; }
    }

    private static Card card(String title, JPanel content) {
        return Panels.pad(new Card(new ColumnLayout(6), Panels.pad(Texts.heading(title), 0, 6, 0, 0), content), 12, 10, 10, 10);
    }

    @Override
    protected void update() {
        LocalDate today = LocalDate.now();
        Totals totals = app.dashboard().getTotals(today);
        setNote(totals.openHours() == 0 ? "" : "Open ideas need about " + totals.openHours() + " hours");
        showNumbers(totals);
        activity.refresh();
        showPipeline();
        showRecords();

        shares.removeAll();
        shares.add(new BarList("By platform", app.dashboard().getByPlatform(), "No ideas yet.",
                key -> window.openIdeas(filter -> filter.getPlatforms().add((Platform) key))));
        shares.add(new BarList("By category", app.dashboard().getByCategory(), "No ideas yet.",
                key -> window.openIdeas(filter -> filter.getCategories().add((Category) key))));
        shares.add(new BarList("By content pillar", app.dashboard().getByPillar(), "No ideas yet.",
                key -> window.openIdeas(filter -> filter.getPillars().add((ContentPillar) key))));

        lists.removeAll();
        lists.add(card("High priority", IdeaRows.of(window, app.dashboard().getHighPriority(LIST_LENGTH),
                idea -> idea.getPriority().getLabel(), "Nothing urgent.")));
        lists.add(card("Recently updated", IdeaRows.of(window, app.dashboard().getRecentlyUpdated(LIST_LENGTH),
                idea -> Dates.ago(idea.getUpdatedAt()), "No ideas yet.")));
        lists.add(card("Upcoming", IdeaRows.of(window, app.dashboard().getUpcoming(today, LIST_LENGTH),
                idea -> Dates.day(idea.getPublishDate()), "Nothing is scheduled.")));
        revalidate();
        repaint();
    }

    private void showNumbers(Totals totals) {
        numbers.removeAll();
        numbers.add(new StatStrip()
                .add("Total ideas", totals.total(), totals.archived() + " archived", () -> window.openIdeas(new IdeaFilter()))
                .add("New this week", totals.newThisWeek(), null, () -> window.openIdeas(filter -> filter.setWhen(IdeaFilter.When.ADDED_THIS_WEEK)))
                .add("In development", totals.inDevelopment(), null, () -> openStatus(IdeaStatus.DEVELOPING))
                .add("Ready", totals.ready(), null, () -> openStatus(IdeaStatus.READY))
                .add("In production", totals.inProduction(), null, () -> openStatus(IdeaStatus.IN_PRODUCTION))
                .add("Published", totals.published(), null, () -> openStatus(IdeaStatus.PUBLISHED))
                .add("High priority", totals.highPriority(), null, () -> window.openIdeas(filter -> {
                    filter.getPriorities().addAll(List.of(Priority.HIGH, Priority.URGENT));
                    filter.getStatuses().addAll(java.util.Arrays.stream(IdeaStatus.values()).filter(IdeaStatus::isOpen).toList());
                }))
                .add("Overdue", totals.overdue(), null, () -> window.openIdeas(filter -> filter.setWhen(IdeaFilter.When.OVERDUE))));
    }

    private void openStatus(IdeaStatus status) {
        window.openIdeas(filter -> filter.getStatuses().add(status));
    }

    private void showPipeline() {
        pipeline.removeAll();
        app.dashboard().countByStatus().forEach((status, count) -> {
            VaultRow row = new VaultRow(status.getLabel() + ": " + count, () -> openStatus(status));
            Panels.pad(row, 6, 6, 6, 8);
            row.add(new JLabel(ShapeIcon.status(status)));
            row.add(count == 0 ? Texts.muted(status.getLabel()) : Texts.secondary(status.getLabel()), RowLayout.GROW);
            row.add(count == 0 ? Texts.muted("0") : Texts.strong(String.format("%,d", count)));
            pipeline.add(row);
        });
    }

    /** The newest ideas with everything needed to manage them: open, edit, delete. */
    private void showRecords() {
        List<Idea> newest = MergeSort.sort(model().getExistingIdeas(), Comparator.comparing(Idea::getCreatedAt).reversed());
        records.removeAll();
        if (newest.isEmpty()) {
            records.add(new Card(new ColumnLayout(0), new EmptyState("lightbulb", "No ideas yet",
                    "The newest ideas will be listed here.", Buttons.primary("New idea", "plus", window::newIdea))));
            return;
        }
        JPanel rows = Panels.column(0);
        for (Idea idea : newest.subList(0, Math.min(RECORDS, newest.size()))) {
            rows.add(createRecord(idea));
        }
        JPanel heading = Panels.sides(Panels.pad(Texts.heading("Recently added"), 0, 6, 0, 0),
                Buttons.link("Manage all " + String.format("%,d", newest.size()), () -> window.openIdeas(new IdeaFilter())));
        records.add(Panels.pad(new Card(new ColumnLayout(6), heading, rows), 12, 10, 8, 10));
    }

    private VaultRow createRecord(Idea idea) {
        VaultRow row = new VaultRow(idea.getKey() + " " + idea.getTitle(), () -> window.openIdea(idea));
        Panels.pad(row, 3, 6, 3, 4);
        row.setComponentPopupMenu(IdeaMenu.create(window, idea));
        row.add(new JLabel(ShapeIcon.status(idea.getStatus())));
        row.add(fixed(Texts.muted(idea.getKey()), 46));
        row.add(Texts.body(idea.getTitle()), RowLayout.GROW);
        row.add(fixed(Texts.muted(idea.getStatus().getLabel()), 90));
        row.add(fixed(Texts.muted(idea.getPlatform() == null ? "" : idea.getPlatform().getLabel()), 76));
        row.add(fixed(Texts.muted("Added " + Dates.inSentence(Dates.ago(idea.getCreatedAt()))), 116));
        if (canEdit()) {
            row.add(Panels.row(0, Buttons.icon("pencil", "Edit " + idea.getKey(), () -> IdeaDialog.edit(window, idea).open()),
                    Buttons.icon("trash-2", "Move " + idea.getKey() + " to the trash", () -> window.moveToTrash(List.of(idea)))));
        }
        return row;
    }

    /** The same width in every row, so the rows read like a table. */
    private static JLabel fixed(JLabel label, int width) {
        label.setPreferredSize(new java.awt.Dimension(width, label.getPreferredSize().height));
        return label;
    }
}
