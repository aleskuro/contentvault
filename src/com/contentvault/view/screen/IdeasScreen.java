package com.contentvault.view.screen;

import java.awt.BorderLayout;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;

import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaSort;
import com.contentvault.model.SavedView;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.calendar.CalendarPanel;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FileDialogs;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Switcher;
import com.contentvault.view.component.Texts;
import com.contentvault.view.idea.BoardView;
import com.contentvault.view.idea.BulkBar;
import com.contentvault.view.idea.FilterBar;
import com.contentvault.view.idea.FilterBar.Kind;
import com.contentvault.view.idea.GridView;
import com.contentvault.view.idea.IdeaMenu;
import com.contentvault.view.idea.IdeaView;
import com.contentvault.view.idea.ListView;
import com.contentvault.view.idea.Selection;
import com.contentvault.view.idea.TableView;
import com.contentvault.view.theme.Icons;

/** Every idea, in five views, with search, filters, sorting, pages and bulk changes. */
public class IdeasScreen extends Screen {

    private static final long serialVersionUID = 1L;
    private static final String VIEW_SETTING = "ideas.view";
    private static final String SIZE_SETTING = "ideas.page_size";

    private enum Mode {
        GRID("Grid", "layout-grid"), LIST("List", "list"), TABLE("Table", "table-2"),
        BOARD("Board", "square-kanban"), CALENDAR("Calendar", "calendar-days");

        private final String label;
        private final String icon;

        Mode(String label, String icon) {
            this.label = label;
            this.icon = icon;
        }

        /** The board and the calendar arrange ideas themselves and show all of them. */
        boolean hasPages() { return this == GRID || this == LIST || this == TABLE; }
    }

    private transient IdeaFilter filter = new IdeaFilter();
    private IdeaSort sort = IdeaSort.UPDATED;
    private boolean ascending;
    private Mode mode;
    private int page;
    private int pageSize;
    private transient List<Idea> found = List.of();

    private final transient Selection selection = new Selection(this::refresh);
    private final JTextField search;
    private final FilterBar filters;
    private final ChoiceField<IdeaSort> sortField = ChoiceField.of(IdeaSort.class, "Sort", false);
    private final JButton directionButton = Buttons.icon("arrow-down", "Change the direction", this::flipDirection);
    private final Switcher<Mode> modes = new Switcher<>(this::setMode);
    private final BulkBar bulkBar;
    private final transient Map<Mode, IdeaView> views = new EnumMap<>(Mode.class);
    private final CalendarPanel calendar;
    private final JPanel stage = Panels.with(new BorderLayout());
    private final JPanel sortGroup;
    private final JPanel footer = Panels.with(new RowLayout(8));
    private final JLabel range = Texts.muted("");
    private final JButton previous = Buttons.icon("chevron-left", "Previous page", () -> turnPage(-1));
    private final JButton next = Buttons.icon("chevron-right", "Next page", () -> turnPage(1));

    public IdeasScreen(MainFrame window) {
        super(window, "All Ideas");
        mode = readMode();
        pageSize = Integer.parseInt(app.getSetting(SIZE_SETTING, "50"));

        JButton[] more = new JButton[1];
        more[0] = Buttons.icon("ellipsis", "Save this view, export, find duplicates", () -> openMenu(more[0]));
        for (Mode option : Mode.values()) {
            modes.add(option, option.label, option.icon);
        }
        modes.setValue(mode);
        addAction(modes);
        addAction(more[0]);
        addAction(Buttons.primary("New idea", "plus", window::newIdea));

        search = Fields.search("Search ideas", this::searchTyped);
        search.setColumns(17);
        filters = new FilterBar(window, filter, EnumSet.of(Kind.STATUS, Kind.PRIORITY, Kind.PLATFORM, Kind.CATEGORY, Kind.TAG),
                EnumSet.complementOf(EnumSet.of(Kind.STATUS, Kind.PRIORITY, Kind.PLATFORM, Kind.CATEGORY, Kind.TAG)), this::filterChanged);
        sortField.flat().setValue(sort);
        sortField.onChange(value -> sortBy(value, value.isAscendingFirst()));
        sortGroup = Panels.row(0, sortField, directionButton);
        JPanel toolbar = Panels.with(new RowLayout(8, true));
        toolbar.add(search);
        toolbar.add(filters, RowLayout.GROW);
        toolbar.add(sortGroup);
        Panels.pad(toolbar, 10, 24, 10, 20);
        Panels.line(toolbar, 0, 0, 1, 0);
        bulkBar = new BulkBar(window, selection, anchor -> openExportMenu(anchor, selection.toList()));

        TableView table = new TableView(window, selection, this::clickHeading);
        views.put(Mode.GRID, new GridView(window, selection));
        views.put(Mode.LIST, new ListView(window, selection));
        views.put(Mode.TABLE, table);
        views.put(Mode.BOARD, new BoardView(window));
        calendar = new CalendarPanel(window);

        ChoiceField<Integer> size = new ChoiceField<>(() -> List.of(25, 50, 100), count -> count + " per page", count -> null, "", false);
        size.flat().setValue(pageSize);
        size.onChange(this::setPageSize);
        footer.add(range, RowLayout.GROW);
        footer.add(size);
        footer.add(previous);
        footer.add(next);
        Panels.pad(footer, 5, 24, 5, 20);
        Panels.line(footer, 1, 0, 0, 0);

        JPanel content = Panels.with(new BorderLayout());
        content.add(Panels.column(0, toolbar, bulkBar), BorderLayout.NORTH);
        content.add(stage, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        setContent(content);
        addKeys(content);
    }

    private Mode readMode() {
        String saved = app.getSetting(VIEW_SETTING, Mode.LIST.name());
        for (Mode option : Mode.values()) {
            if (option.name().equals(saved)) {
                return option;
            }
        }
        return Mode.LIST;
    }

    private void addKeys(JComponent content) {
        Fields.onKey(content, "DELETE", () -> {
            if (!keyTargets().isEmpty()) {
                window.moveToTrash(keyTargets());
            }
        });
        Fields.onKey(content, "ctrl D", () -> {
            if (!keyTargets().isEmpty()) {
                IdeaMenu.duplicate(window, keyTargets());
            }
        });
        Fields.onKey(content, "ctrl A", () -> selection.toggleAll(currentPage()));
    }

    /** What a key works on: the ticked ideas, or else the one the keyboard is on. */
    private List<Idea> keyTargets() {
        Idea focused = selection.size() > 0 || !views.containsKey(mode) ? null : views.get(mode).getFocused();
        return focused == null ? selection.toList() : List.of(focused);
    }

    // Filters and order

    public void setFilter(IdeaFilter newFilter) {
        filter = newFilter;
        search.setText(filter.getText());
        filters.setFilter(filter);
        page = 0;
    }

    private void searchTyped() {
        if (!filter.getText().equals(search.getText())) {
            filter.setText(search.getText());
            filterChanged();
        }
    }

    private void filterChanged() {
        page = 0;
        refresh();
    }

    private void sortBy(IdeaSort newSort, boolean newAscending) {
        sort = newSort;
        ascending = newAscending;
        sortField.setValue(sort);
        page = 0;
        refresh();
    }

    private void clickHeading(IdeaSort heading) {
        sortBy(heading, heading == sort ? !ascending : heading.isAscendingFirst());
    }

    private void flipDirection() {
        sortBy(sort, !ascending);
    }

    private void setMode(Mode newMode) {
        mode = newMode;
        app.saveSetting(VIEW_SETTING, mode.name());
        refresh();
    }

    private void setPageSize(int size) {
        pageSize = size;
        page = 0;
        app.saveSetting(SIZE_SETTING, String.valueOf(size));
        refresh();
    }

    private void turnPage(int step) {
        page += step;
        refresh();
    }

    private List<Idea> currentPage() {
        int start = page * pageSize;
        return mode.hasPages() ? found.subList(start, Math.min(found.size(), start + pageSize)) : found;
    }

    @Override
    public void focusSearch() {
        search.requestFocusInWindow();
        search.selectAll();
    }

    // Showing

    @Override
    protected void update() {
        filters.rebuild();
        found = app.ideas().find(filter, sort, ascending);
        page = Math.max(0, Math.min(page, (found.size() - 1) / pageSize));
        selection.keepOnly(found);
        bulkBar.refresh();
        setNote(found.size() == 1 ? "1 idea" : String.format("%,d ideas", found.size()));
        sortGroup.setVisible(mode.hasPages());
        directionButton.setIcon(Icons.get(ascending ? "arrow-up" : "arrow-down", 14));

        JComponent content = createContent();
        if (stage.getComponentCount() == 0 || stage.getComponent(0) != content) {
            stage.removeAll();
            stage.add(content);
        }
        footer.setVisible(mode.hasPages() && !found.isEmpty());
        int start = page * pageSize;
        range.setText(String.format("%,d–%,d of %,d", start + 1, Math.min(found.size(), start + pageSize), found.size()));
        previous.setEnabled(page > 0);
        next.setEnabled(start + pageSize < found.size());
        revalidate();
        repaint();
    }

    private JComponent createContent() {
        if (mode == Mode.CALENDAR) {
            calendar.show(filter, true);
            return calendar;
        }
        IdeaView view = views.get(mode);
        if (view instanceof BoardView board) {
            board.show(filter);
            return board.getComponent();
        }
        if (found.isEmpty()) {
            boolean filtered = filter.getActiveCount() > 0 || !filter.getText().isBlank();
            return filtered
                    ? new EmptyState("search", "No ideas match", "Try fewer filters or another word.",
                            Buttons.secondary("Clear filters", null, () -> {
                                setFilter(new IdeaFilter());
                                refresh();
                            }))
                    : new EmptyState("lightbulb", "No ideas yet", "Write down the first one. You only need a title.",
                            Buttons.primary("New idea", "plus", window::newIdea));
        }
        if (view instanceof TableView table) {
            table.setSort(sort, ascending);
        }
        view.show(currentPage());
        return view.getComponent();
    }

    // Menu

    private void openMenu(JButton anchor) {
        JPopupMenu menu = new JPopupMenu();
        menu.add(menuItem("Save this view…", "bookmark", this::saveView));
        menu.add(menuItem("Find possible duplicates", "copy", () -> window.open(new DuplicatesScreen(window))));
        menu.addSeparator();
        addExportItems(menu, found);
        menu.show(anchor, 0, anchor.getHeight() + 4);
    }

    private void openExportMenu(JButton anchor, List<Idea> ideas) {
        JPopupMenu menu = new JPopupMenu();
        addExportItems(menu, ideas);
        menu.show(anchor, 0, anchor.getHeight() + 4);
    }

    private void addExportItems(JPopupMenu menu, List<Idea> ideas) {
        String count = ideas.size() == 1 ? "1 idea" : String.format("%,d ideas", ideas.size());
        menu.add(menuItem("Export " + count + " as CSV…", "table-2", () -> export(ideas, "csv")));
        menu.add(menuItem("Export " + count + " as JSON…", "code", () -> export(ideas, "json")));
    }

    private static JMenuItem menuItem(String text, String icon, Runnable action) {
        JMenuItem item = new JMenuItem(text, Icons.get(icon, 14));
        item.addActionListener(event -> action.run());
        return item;
    }

    private void saveView() {
        if (Dialogs.ask(window, "Save this view", "Name", "", "Save view",
                name -> app.ideas().saveView(SavedView.Scope.IDEAS, name, filter.toQuery()))) {
            window.toast("Saved. You can open it from the sidebar.");
        }
    }

    private void export(List<Idea> ideas, String format) {
        Path target = FileDialogs.chooseTarget(window, "content-vault-ideas-" + LocalDate.now() + "." + format);
        if (target == null) {
            return;
        }
        window.runWithFiles(() -> {
            if (format.equals("csv")) {
                app.export().exportCsv(ideas, target);
            } else {
                app.export().exportJson(ideas, target);
            }
            window.toast("Exported to " + target.getFileName());
        });
    }

    /** For tests and other screens that need to know what is ticked. */
    public Set<Idea> getSelected() { return Set.copyOf(selection.toList()); }
}
