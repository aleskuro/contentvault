package com.contentvault.view.library;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntConsumer;

import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.algorithm.LinearSearch;
import com.contentvault.algorithm.MergeSort;
import com.contentvault.model.Choice;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.Tag;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FilterButton;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.TileLayout;

/** The library itself: filters on top, tiles below, and the details of the chosen item on the right. */
public class LibraryPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int DETAIL_WIDTH = 350;
    private static final int LIMIT = 200;

    /** How the tiles are ordered. */
    private enum Order implements Choice {
        UPDATED("Last updated", Comparator.comparing(Resource::getUpdatedAt).reversed()),
        CREATED("Newest first", Comparator.comparing(Resource::getCreatedAt).reversed()),
        TITLE("Title A to Z", Comparator.comparing(Resource::getTitle, String.CASE_INSENSITIVE_ORDER)),
        TYPE("Type", Comparator.comparing(Resource::getType)),
        SIZE("Largest first", Comparator.comparingLong((Resource item) -> item.getFile() == null ? 0 : item.getFile().getSizeBytes()).reversed());

        private final String label;
        private final Comparator<Resource> comparator;

        Order(String label, Comparator<Resource> comparator) {
            this.label = label;
            this.comparator = comparator;
        }

        @Override
        public String getLabel() { return label; }
    }

    private final transient MainFrame window;
    private final JTextField search = Fields.search("Search the library", this::refresh);
    private final FilterButton<ResourceType> types;
    private final FilterButton<Tag> tags;
    private final ChoiceField<Order> order = ChoiceField.of(Order.class, "Sort", false);
    private final JPanel tiles = Panels.pad(Panels.with(new TileLayout(204, 6, 14)), 18, 24, 24, 24);
    private final JPanel side = Panels.line(Panels.with(new BorderLayout()), 0, 1, 0, 0);
    private final transient IntConsumer whenCounted;
    private ResourcePanel detail;

    /** @param whenCounted gets the number of items that match the filters, every time it may have changed */
    public LibraryPanel(MainFrame window, IntConsumer whenCounted) {
        super(new BorderLayout());
        this.window = window;
        this.whenCounted = whenCounted;
        setOpaque(false);
        search.setColumns(17);
        types = new FilterButton<>("Type", () -> List.of(ResourceType.values()), ResourceType::getLabel, ChoiceField::iconOf, this::refresh);
        tags = new FilterButton<>("Tag", () -> window.getApp().getModel().getTags(), Tag::getName, ShapeIcon::dot, this::refresh);
        order.flat().setValue(Order.UPDATED);
        order.onChange(value -> refresh());
        JPanel toolbar = Panels.with(new RowLayout(14));
        toolbar.add(search);
        toolbar.add(Panels.wrap(6, types, tags), RowLayout.GROW);
        toolbar.add(order);
        Panels.pad(toolbar, 8, 24, 8, 20);
        Panels.line(toolbar, 0, 0, 1, 0);
        side.setPreferredSize(new Dimension(DETAIL_WIDTH, 0));
        side.setVisible(false);
        add(toolbar, BorderLayout.NORTH);
        add(Panels.scroll(tiles), BorderLayout.CENTER);
        add(side, BorderLayout.EAST);
        Fields.onKey(this, "ESCAPE", () -> select(null));
    }

    public JTextField getSearch() { return search; }

    /** Shows the details of an item, or closes them for null. */
    public void select(Resource resource) {
        flush();
        detail = null;
        side.removeAll();
        if (resource != null) {
            showDetail(resource);
        }
        side.setVisible(resource != null);
        refresh();
    }

    private void showDetail(Resource resource) {
        detail = new ResourcePanel(window, resource, () -> select(null));
        side.removeAll();
        side.add(Panels.scroll(detail));
    }

    public void flush() {
        if (detail != null) {
            detail.flush();
        }
    }

    private List<Resource> find() {
        String text = search.getText().trim().toLowerCase();
        Set<ResourceType> chosenTypes = EnumSet.noneOf(ResourceType.class);
        chosenTypes.addAll(types.getValues());
        Set<Tag> chosenTags = new HashSet<>(tags.getValues());
        List<Resource> found = LinearSearch.findAll(window.getApp().getModel().getResources(), item -> item.isActive()
                && (chosenTypes.isEmpty() || chosenTypes.contains(item.getType()))
                && (chosenTags.isEmpty() || item.getTags().stream().anyMatch(chosenTags::contains))
                && (text.isEmpty() || item.getSearchFields().stream().anyMatch(field -> field.text().toLowerCase().contains(text))));
        return MergeSort.sort(found, order.getValue().comparator);
    }

    /** The file and type that the open details were built for. A change of either needs a new panel. */
    private transient Object shown;

    public final void refresh() {
        List<Resource> found = find();
        whenCounted.accept(found.size());
        if (detail != null) {
            Resource resource = detail.getResource();
            Object now = List.of(Objects.requireNonNullElse(resource.getFile(), ""), resource.isArchived());
            if (resource.isTrashed() || !window.getApp().getModel().getResources().contains(resource)) {
                detail = null;
                side.removeAll();
                side.setVisible(false);
            } else if (shown != null && !shown.equals(now)) {
                showDetail(resource);
            }
            shown = now;
        } else {
            shown = null;
        }
        if (detail != null) {
            detail.refresh();
        }
        showTiles(found);
        revalidate();
        repaint();
    }

    private void showTiles(List<Resource> found) {
        tiles.removeAll();
        tiles.setLayout(found.isEmpty() ? new ColumnLayout(0) : new TileLayout(204, 6, 14));
        if (found.isEmpty()) {
            boolean filtered = !search.getText().isBlank() || !types.getValues().isEmpty() || !tags.getValues().isEmpty();
            tiles.add(filtered ? new EmptyState("search", "Nothing matches", "Try another word or fewer filters.")
                    : new EmptyState("library", "The library is empty", "Upload files or drop them here. Save hooks, captions and links you want to use again."));
            return;
        }
        for (Resource resource : found.subList(0, Math.min(LIMIT, found.size()))) {
            ResourceCard card = new ResourceCard(window, resource, () -> select(resource));
            card.setSelected(detail != null && detail.getResource() == resource);
            tiles.add(card);
        }
        if (found.size() > LIMIT) {
            tiles.add(new EmptyState("search", (found.size() - LIMIT) + " more", "Search or filter to see them.",
                    Buttons.quiet("Go to the search box", null, search::requestFocusInWindow)));
        }
    }
}
