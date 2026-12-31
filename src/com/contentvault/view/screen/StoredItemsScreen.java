package com.contentvault.view.screen;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.algorithm.LinearSearch;
import com.contentvault.model.Idea;
import com.contentvault.model.ItemKind;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.VaultItem;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Switcher;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.idea.ItemIcons;

/** What the archive and the trash have in common: a list of mixed items that can be ticked and brought back. */
abstract class StoredItemsScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final JTextField search = Fields.search("Search by title", this::refresh);
    private final JPanel rows = Panels.pad(Panels.column(0), 8, 14, 24, 14);
    private final JPanel selectionActions = Panels.row(8);
    private final JLabel selectionCount = Texts.strong("");
    private final transient Set<VaultItem> selected = new LinkedHashSet<>();
    private transient ItemKind kind;

    protected StoredItemsScreen(MainFrame window, String title) {
        super(window, title);
        search.setColumns(18);
        Switcher<String> kinds = new Switcher<String>(value -> {
            kind = value.isEmpty() ? null : ItemKind.valueOf(value);
            refresh();
        }).add("", "All", null).add(ItemKind.IDEA.name(), "Ideas", null).add(ItemKind.RESOURCE.name(), "Resources", null)
                .add(ItemKind.RESEARCH.name(), "Research", null);
        kinds.setValue("");
        selectionActions.add(selectionCount);
        JPanel toolbar = Panels.with(new RowLayout(12));
        toolbar.add(search);
        toolbar.add(Panels.wrap(0, kinds), RowLayout.GROW);
        toolbar.add(selectionActions);
        Panels.pad(toolbar, 8, 24, 8, 20);
        Panels.line(toolbar, 0, 0, 1, 0);
        JPanel content = Panels.with(new BorderLayout());
        content.add(toolbar, BorderLayout.NORTH);
        content.add(Panels.scroll(rows), BorderLayout.CENTER);
        setContent(content);
    }

    /** Adds a button for the ticked items. */
    protected void addSelectionAction(JButton button) { selectionActions.add(button); }

    protected List<VaultItem> getSelected() { return new ArrayList<>(selected); }

    protected abstract List<VaultItem> findItems();

    /** Small text at the end of a row, such as when it was deleted. */
    protected abstract String describe(VaultItem item);

    protected abstract EmptyState createEmptyState();

    /** Buttons at the end of a row. */
    protected abstract JPanel createActions(VaultItem item);

    /** Whether an item can be opened from here. */
    protected abstract boolean opens();

    @Override
    public void focusSearch() { search.requestFocusInWindow(); }

    @Override
    protected void update() {
        String text = search.getText().trim().toLowerCase();
        List<VaultItem> all = findItems();
        List<VaultItem> found = LinearSearch.findAll(all,
                item -> (kind == null || item.getKind() == kind) && item.getTitle().toLowerCase().contains(text));
        selected.retainAll(found);
        setNote(all.isEmpty() ? "" : all.size() == 1 ? "1 item" : all.size() + " items");
        selectionActions.setVisible(!selected.isEmpty() && canEdit());
        selectionCount.setText(selected.size() + " selected");
        rows.removeAll();
        if (all.isEmpty()) {
            rows.add(createEmptyState());
        } else if (found.isEmpty()) {
            rows.add(new EmptyState("search", "Nothing matches", "Try another word or show all kinds."));
        }
        for (VaultItem item : found) {
            rows.add(createRow(item));
        }
        revalidate();
        repaint();
    }

    private VaultRow createRow(VaultItem item) {
        VaultRow row = new VaultRow(item.getTitle(), opens() ? () -> open(item) : null);
        row.setSelected(selected.contains(item));
        if (canEdit()) {
            JCheckBox box = new JCheckBox();
            box.setOpaque(false);
            box.setSelected(selected.contains(item));
            box.getAccessibleContext().setAccessibleName("Select " + item.getTitle());
            box.addActionListener(event -> {
                if (!selected.remove(item)) {
                    selected.add(item);
                }
                refresh();
            });
            row.add(box);
        }
        row.add(new JLabel(ItemIcons.of(item)));
        row.add(Texts.body(item.getTitle()), RowLayout.GROW);
        row.add(Texts.muted(item.getTypeLabel()));
        row.add(Texts.muted(describe(item)));
        if (canEdit()) {
            row.add(createActions(item));
        }
        return row;
    }

    private void open(VaultItem item) {
        if (item instanceof Idea idea) {
            window.openIdea(idea);
        } else if (item instanceof Resource resource) {
            window.openResource(resource);
        } else {
            window.openResearch((ResearchRecord) item);
        }
    }
}
