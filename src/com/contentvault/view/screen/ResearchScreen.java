package com.contentvault.view.screen;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.algorithm.LinearSearch;
import com.contentvault.algorithm.MergeSort;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.ResearchType;
import com.contentvault.model.Tag;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FilterButton;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.ResearchDialog;
import com.contentvault.view.library.ResearchPanel;

/** Sources and findings: a list on the left, the chosen record on the right. */
public class ResearchScreen extends Screen {

    private static final long serialVersionUID = 1L;
    private static final int LIST_WIDTH = 330;

    private final JTextField search = Fields.search("Search research", this::refresh);
    private final FilterButton<ResearchType> types = new FilterButton<>("Type", () -> List.of(ResearchType.values()), ResearchType::getLabel,
            ChoiceField::iconOf, this::refresh);
    private final FilterButton<Tag> tags = new FilterButton<>("Tag", () -> model().getTags(), Tag::getName, ShapeIcon::dot, this::refresh);
    private final JPanel rows = Panels.pad(Panels.column(0), 6, 8, 16, 8);
    private final JPanel detail = Panels.with(new BorderLayout());
    private ResearchPanel panel;
    private boolean shownArchived;

    public ResearchScreen(MainFrame window) {
        super(window, "Research Vault");
        if (canEdit()) {
            addAction(Buttons.primary("New research", "plus", this::create));
        }
        JPanel filters = Panels.column(8, search, Panels.wrap(6, types, tags));
        Panels.pad(filters, 12, 16, 8, 16);
        Panels.line(filters, 0, 0, 1, 0);

        JPanel list = Panels.line(Panels.with(new BorderLayout()), 0, 0, 0, 1);
        list.add(filters, BorderLayout.NORTH);
        list.add(Panels.scroll(rows), BorderLayout.CENTER);
        list.setPreferredSize(new Dimension(LIST_WIDTH, 0));
        JPanel content = Panels.with(new BorderLayout());
        content.add(list, BorderLayout.WEST);
        content.add(detail, BorderLayout.CENTER);
        setContent(content);
    }

    private void create() {
        ResearchDialog dialog = new ResearchDialog(window);
        if (dialog.open()) {
            select(dialog.getCreated());
        }
    }

    public void select(ResearchRecord record) {
        leave();
        show(record);
        refresh();
    }

    private void show(ResearchRecord record) {
        detail.removeAll();
        panel = record == null ? null : new ResearchPanel(window, record);
        shownArchived = record != null && record.isArchived();
        if (panel != null) {
            detail.add(Panels.scroll(panel));
        }
    }

    private List<ResearchRecord> find() {
        String text = search.getText().trim().toLowerCase();
        Set<ResearchType> chosenTypes = new HashSet<>(types.getValues());
        Set<Tag> chosenTags = new HashSet<>(tags.getValues());
        List<ResearchRecord> found = LinearSearch.findAll(model().getResearch(), record -> record.isActive()
                && (chosenTypes.isEmpty() || chosenTypes.contains(record.getType()))
                && (chosenTags.isEmpty() || record.getTags().stream().anyMatch(chosenTags::contains))
                && (text.isEmpty() || record.getSearchFields().stream().anyMatch(field -> field.text().toLowerCase().contains(text))));
        return MergeSort.sort(found, Comparator.comparing(ResearchRecord::getCreatedAt).reversed());
    }

    @Override
    public void focusSearch() { search.requestFocusInWindow(); }

    @Override
    protected void update() {
        List<ResearchRecord> found = find();
        setNote(found.size() == 1 ? "1 record" : found.size() + " records");
        ResearchRecord current = panel == null ? null : panel.getRecord();
        if (current != null && (current.isTrashed() || !model().getResearch().contains(current))) {
            show(null);
        } else if (current != null && current.isArchived() != shownArchived) {
            show(current);
        }
        if (panel == null && !found.isEmpty()) {
            show(found.get(0));
        }
        rows.removeAll();
        for (ResearchRecord record : found) {
            rows.add(createRow(record));
        }
        if (found.isEmpty() && panel != null) {
            rows.add(Panels.pad(Texts.muted("No record matches."), 10, 10, 10, 10));
        }
        if (panel == null) {
            boolean empty = model().getResearch().stream().noneMatch(ResearchRecord::isActive);
            detail.removeAll();
            detail.add(empty ? new EmptyState("flask-conical", "No research yet",
                    "Save articles, statistics, competitor posts and your own tests,\nand connect them to the ideas they support.")
                    : new EmptyState("search", "Nothing matches", "Try another word or fewer filters."));
        } else {
            panel.refresh();
        }
        revalidate();
        repaint();
    }

    private VaultRow createRow(ResearchRecord record) {
        VaultRow row = new VaultRow(record.getTitle(), () -> select(record));
        row.setSelected(panel != null && panel.getRecord() == record);
        int uses = VaultModel.withoutTrashed(model().getIdeasUsing(record)).size();
        String details = record.getType().getLabel() + "  ·  " + (uses == 0 ? Dates.day(record.getCreatedAt().toLocalDate()) : uses == 1 ? "1 idea" : uses + " ideas");
        row.add(Panels.column(2, Texts.body(record.getTitle()), Texts.muted(details)), RowLayout.GROW);
        return row;
    }

    @Override
    public void leave() {
        if (panel != null) {
            panel.flush();
        }
    }
}
