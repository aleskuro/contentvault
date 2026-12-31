package com.contentvault.view.screen;

import java.awt.BorderLayout;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;

import com.contentvault.algorithm.MergeSort;
import com.contentvault.controller.SearchController.Kind;
import com.contentvault.controller.SearchController.Mode;
import com.contentvault.controller.SearchController.Query;
import com.contentvault.controller.SearchController.Report;
import com.contentvault.controller.SearchController.Result;
import com.contentvault.model.Campaign;
import com.contentvault.model.Category;
import com.contentvault.model.Choice;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.Label;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.SavedView;
import com.contentvault.model.Tag;
import com.contentvault.model.VaultItem;
import com.contentvault.util.ValidationException;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FilterButton;
import com.contentvault.view.component.MatchText;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.idea.ItemIcons;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** Searches everything in the workspace while someone types. */
public class SearchScreen extends Screen {

    private static final long serialVersionUID = 1L;
    private static final int LIMIT = 100;

    private enum Order implements Choice {
        MATCH("Best match"), UPDATED("Last updated"), TITLE("Title A to Z"), KIND("Kind");

        private final String label;

        Order(String label) {
            this.label = label;
        }

        @Override
        public String getLabel() { return label; }

        private List<Result> sort(List<Result> results) {
            return switch (this) {
                case MATCH -> results; // Already in this order.
                case UPDATED -> MergeSort.sort(results, Comparator.comparing(Result::updatedAt).reversed());
                case TITLE -> MergeSort.sort(results, Comparator.comparing(Result::title, String.CASE_INSENSITIVE_ORDER));
                case KIND -> MergeSort.sort(results, Comparator.comparing(Result::kind));
            };
        }
    }

    private final JTextField field = Fields.search("Search ideas, scripts, research, files, tags…", this::refresh);
    private final ChoiceField<Mode> mode = ChoiceField.of(Mode.class, "Search in", false);
    private final FilterButton<Kind> kinds = new FilterButton<>("Kind", () -> List.of(Kind.values()), Kind::getLabel, kind -> null, this::refresh);
    private final JCheckBox archived = new JCheckBox("Include the archive");
    private final ChoiceField<Order> order = ChoiceField.of(Order.class, "Sort", false);
    private final JLabel summary = Texts.muted(" ");
    private final JPanel results = Panels.column(0);
    private final JButton save;

    public SearchScreen(MainFrame window, String text) {
        super(window, "Search");
        save = Buttons.secondary("Save search", "bookmark", this::saveSearch);
        addAction(save);
        field.setText(text);
        field.setFont(Theme.font(15));
        Fields.makeLarge(field);
        Fields.onKey(field, "DOWN", () -> VaultRow.focusFirst(results));
        mode.setValue(Mode.EVERYTHING);
        mode.onChange(value -> {
            field.putClientProperty("JTextField.placeholderText", value.isDate() ? "A date, for example 2027-03-15" : "Search");
            field.requestFocusInWindow();
            refresh();
        });
        archived.setOpaque(false);
        archived.addActionListener(event -> refresh());
        order.flat().setValue(Order.MATCH);
        order.onChange(value -> refresh());

        JPanel search = Panels.with(new RowLayout(8));
        search.add(field, RowLayout.GROW);
        search.add(mode);
        JPanel options = Panels.with(new RowLayout(14));
        options.add(summary, RowLayout.GROW);
        options.add(kinds);
        options.add(archived);
        options.add(order);
        JPanel top = Panels.pad(Panels.column(8, search, options), 16, 24, 8, 24);
        Panels.line(top, 0, 0, 1, 0);
        JPanel content = Panels.with(new BorderLayout());
        content.add(top, BorderLayout.NORTH);
        content.add(Panels.scroll(Panels.pad(results, 8, 14, 24, 14)), BorderLayout.CENTER);
        setContent(content);
    }

    @Override
    public void focusSearch() {
        field.requestFocusInWindow();
        field.selectAll();
    }

    private Query query() {
        Set<Kind> chosen = EnumSet.noneOf(Kind.class);
        chosen.addAll(kinds.getValues());
        return new Query(field.getText(), mode.getValue(), chosen, archived.isSelected());
    }

    @Override
    protected void update() {
        Query query = query();
        save.setEnabled(!query.text().isBlank() && canEdit());
        results.removeAll();
        if (query.text().isBlank()) {
            summary.setText(" ");
            showSavedSearches();
        } else {
            try {
                show(app.search().search(query), query);
            } catch (ValidationException problem) { // For example a date that is not finished yet.
                summary.setText(" ");
                results.add(new EmptyState("calendar", "Enter a date", problem.getMessage()));
            }
        }
        revalidate();
        repaint();
    }

    private void show(Report report, Query query) {
        int count = report.results().size();
        summary.setText(String.format("%,d %s  ·  %s, %,d %s in %.1f ms", count, count == 1 ? "result" : "results", report.method(),
                report.checked(), report.method().startsWith("binary") ? "steps at most" : "records checked", report.nanoseconds() / 1e6));
        if (count == 0) {
            results.add(new EmptyState("search", "Nothing found", archived.isSelected() ? "Try fewer or shorter words."
                    : "Try fewer or shorter words, or include the archive."));
            return;
        }
        List<String> words = mode.getValue().isDate() ? List.of() : mode.getValue() == Mode.TITLE_STARTS
                ? List.of(query.text().trim().toLowerCase()) : List.of(query.text().trim().toLowerCase().split("\\s+"));
        for (Result result : order.getValue().sort(report.results()).subList(0, Math.min(LIMIT, count))) {
            results.add(createRow(result, words));
        }
        if (count > LIMIT) {
            results.add(Panels.pad(Texts.muted((count - LIMIT) + " more. Add a word to narrow it down."), 10, 10, 0, 0));
        }
    }

    private VaultRow createRow(Result result, List<String> words) {
        VaultRow row = new VaultRow(result.title(), () -> open(result.record()));
        row.add(new JLabel(iconOf(result.record())));
        JPanel text = Panels.column(1, new MatchText(result.title(), words, Theme.font(Theme.BODY), Theme.color("text")));
        if (!result.excerpt().isBlank()) {
            JPanel line = Panels.with(new RowLayout(6));
            if (result.field() != null) {
                line.add(Texts.secondary(result.field() + ":"));
            }
            line.add(new MatchText(result.excerpt(), words, Theme.font(Theme.SMALL), Theme.color("muted")), RowLayout.GROW);
            text.add(line);
        }
        row.add(text, RowLayout.GROW);
        String kind = result.record() instanceof VaultItem item ? item.getTypeLabel() : ((Label) result.record()).getKindName();
        row.add(Texts.muted(kind));
        row.add(Texts.muted(Dates.ago(result.updatedAt())));
        return row;
    }

    private static Icon iconOf(Object record) {
        if (record instanceof VaultItem item) {
            return ItemIcons.of(item);
        } else if (record instanceof ContentCollection collection) {
            return Icons.get(collection.getIcon(), 14, Theme.color(collection.getColor()));
        }
        return ShapeIcon.dot((Label) record);
    }

    /** Items open their own page. Labels open the ideas that use them. */
    private void open(Object record) {
        if (record instanceof Idea idea) {
            window.openIdea(idea);
        } else if (record instanceof Resource resource) {
            window.openResource(resource);
        } else if (record instanceof ResearchRecord research) {
            window.openResearch(research);
        } else if (record instanceof ContentCollection collection) {
            window.openCollection(collection);
        } else if (record instanceof Campaign campaign) {
            window.openCampaign(campaign);
        } else if (record instanceof Category category) {
            window.openIdeas(filter -> filter.getCategories().add(category));
        } else if (record instanceof ContentPillar pillar) {
            window.openIdeas(filter -> filter.getPillars().add(pillar));
        } else if (record instanceof Tag tag) {
            window.openIdeas(filter -> filter.getTags().add(tag));
        }
    }

    // Saved searches

    private void saveSearch() {
        if (Dialogs.ask(window, "Save this search", "Name", field.getText().trim(), "Save search",
                name -> app.ideas().saveView(SavedView.Scope.SEARCH, name, query().toText()))) {
            window.toast("Saved. It is listed here while the search box is empty.");
        }
    }

    private void showSavedSearches() {
        List<SavedView> saved = model().getSavedViews().stream().filter(view -> view.getScope() == SavedView.Scope.SEARCH).toList();
        if (saved.isEmpty()) {
            results.add(new EmptyState("search", "Search the whole vault",
                    "Finds ideas, hooks, scripts, captions, notes, research, files, collections and tags.\nPart of a word is enough."));
            return;
        }
        results.add(Panels.pad(Texts.muted("Saved searches"), 6, 10, 4, 0));
        for (SavedView view : saved) {
            Query query = Query.fromText(view.getQuery());
            VaultRow row = new VaultRow("Saved search " + view.getName(), () -> apply(query));
            row.add(new JLabel(Icons.get("bookmark", 14, Theme.color("muted"))));
            row.add(Texts.body(view.getName()), RowLayout.GROW);
            row.add(Texts.muted("\"" + query.text() + "\" in " + query.mode().getLabel().toLowerCase()));
            if (canEdit()) {
                row.add(Buttons.icon("x", "Delete saved search " + view.getName(), () -> window.run(() -> app.ideas().deleteView(view))));
                JPopupMenu menu = new JPopupMenu();
                JMenuItem delete = new JMenuItem("Delete saved search", Icons.get("trash-2", 14));
                delete.addActionListener(event -> window.run(() -> app.ideas().deleteView(view)));
                menu.add(delete);
                ((JComponent) row).setComponentPopupMenu(menu);
            }
            results.add(row);
        }
    }

    private void apply(Query query) {
        mode.setValue(query.mode());
        kinds.setValues(List.copyOf(query.kinds()));
        archived.setSelected(query.withArchived());
        field.setText(query.text());
        refresh();
    }
}
