package com.contentvault.view.idea;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

import com.contentvault.model.Category;
import com.contentvault.model.Choice;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaSort;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Label;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/**
 * Ideas as a table. Clicking a heading sorts by that column, clicking a title
 * opens the idea, and most other cells can be changed right in the table.
 */
public class TableView implements IdeaView {

    private enum Column {
        CHECK("", 34, null),
        KEY("ID", 58, IdeaSort.NUMBER),
        TITLE("Title", 210, IdeaSort.TITLE),
        STATUS("Status", 122, IdeaSort.STATUS),
        PRIORITY("Priority", 92, IdeaSort.PRIORITY),
        CATEGORY("Category", 106, IdeaSort.CATEGORY),
        PLATFORM("Platform", 92, IdeaSort.PLATFORM),
        DUE("Due", 90, IdeaSort.DUE_DATE),
        PUBLISH("Publish", 98, IdeaSort.PUBLISH_DATE),
        EFFORT("Hours", 58, IdeaSort.EFFORT),
        UPDATED("Updated", 88, IdeaSort.UPDATED);

        private final String title;
        private final int width;
        private final IdeaSort sort;

        Column(String title, int width, IdeaSort sort) {
            this.title = title;
            this.width = width;
            this.sort = sort;
        }
    }

    private final MainFrame window;
    private final Selection selection;
    private final Consumer<IdeaSort> sortBy;
    private final Model model = new Model();
    private final JTable table = new JTable(model) {
        private static final long serialVersionUID = 1L;

        /** Fills a wide window, and scrolls sideways in one that is too narrow for all columns. */
        @Override
        public boolean getScrollableTracksViewportWidth() { return getParent().getWidth() >= getMinimumSize().width; }
    };
    private final JScrollPane scroll = new JScrollPane(table);
    private IdeaSort sort = IdeaSort.UPDATED;
    private boolean ascending;

    /** @param sortBy what clicking a heading does */
    public TableView(MainFrame window, Selection selection, Consumer<IdeaSort> sortBy) {
        this.window = window;
        this.selection = selection;
        this.sortBy = sortBy;
        table.setDefaultRenderer(Object.class, new Cell());
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new Heading());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // The line the keyboard is on. Ticks are separate.
        for (Column column : Column.values()) {
            TableColumn tableColumn = table.getColumnModel().getColumn(column.ordinal());
            tableColumn.setPreferredWidth(column.width);
            tableColumn.setMinWidth(column.width);
            if (column != Column.TITLE) {
                tableColumn.setMaxWidth(column.width); // All other space goes to the title.
            }
        }
        scroll.setBorder(null);
        Panels.pad(scroll, 0, 14, 0, 10);
        scroll.getViewport().setBackground(Theme.color("content"));
        addMouse();
    }

    private void addMouse() {
        table.getTableHeader().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                int index = table.columnAtPoint(event.getPoint());
                if (index == Column.CHECK.ordinal()) {
                    selection.toggleAll(model.ideas);
                } else if (index >= 0) {
                    sortBy.accept(Column.values()[index].sort);
                }
            }
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                int column = table.columnAtPoint(event.getPoint());
                if (row >= 0 && column >= 0 && SwingUtilities.isLeftMouseButton(event)) {
                    clickCell(model.ideas.get(row), Column.values()[column], table.getCellRect(row, column, true));
                }
            }

            @Override
            public void mousePressed(MouseEvent event) { showMenu(event); }

            @Override
            public void mouseReleased(MouseEvent event) { showMenu(event); }

            @Override
            public void mouseMoved(MouseEvent event) {
                boolean title = table.columnAtPoint(event.getPoint()) == Column.TITLE.ordinal();
                table.setCursor(Cursor.getPredefinedCursor(title ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        table.addMouseListener(mouse);
        table.addMouseMotionListener(mouse);
        addKeys();
    }

    private void addKeys() {
        Fields.onKey(table, "ENTER", () -> {
            if (table.getSelectedRow() >= 0) {
                window.openIdea(model.ideas.get(table.getSelectedRow()));
            }
        });
        Fields.onKey(table, "SPACE", () -> {
            if (table.getSelectedRow() >= 0) {
                selection.toggle(model.ideas.get(table.getSelectedRow()));
            }
        });
        // A table has other plans for these keys.
        Fields.onKey(table, "ctrl A", () -> selection.toggleAll(model.ideas));
        Fields.onKey(table, "TAB", table::transferFocus);
        Fields.onKey(table, "shift TAB", table::transferFocusBackward);
        table.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                if (table.getSelectedRow() < 0 && table.getRowCount() > 0) {
                    table.setRowSelectionInterval(0, 0);
                }
            }
        });
    }

    private void showMenu(MouseEvent event) {
        int row = table.rowAtPoint(event.getPoint());
        if (event.isPopupTrigger() && row >= 0) {
            table.setRowSelectionInterval(row, row);
            IdeaMenu.show(window, model.ideas.get(row), table, event.getX(), event.getY());
        }
    }

    private void clickCell(Idea idea, Column column, Rectangle cell) {
        switch (column) {
            case CHECK -> selection.toggle(idea);
            case STATUS -> pick(List.of(IdeaStatus.values()), idea.getStatus(), null, cell, idea, Idea::changeStatus);
            case PRIORITY -> pick(List.of(Priority.values()), idea.getPriority(), null, cell, idea, Idea::setPriority);
            case PLATFORM -> pick(List.of(Platform.values()), idea.getPlatform(), "No platform", cell, idea, Idea::setPlatform);
            case CATEGORY -> new Picker<>(window.getApp().getModel().getCategories(), Label::getName, ShapeIcon::dot,
                    idea.getCategory() == null ? List.of() : List.of(idea.getCategory()), false)
                    .withNone("No category").withCreator(IdeaFields.creator(window, Category::new))
                    .onChange(chosen -> save(idea, i -> i.setCategory(chosen.isEmpty() ? null : chosen.get(0)))).open(table, cell);
            default -> window.openIdea(idea);
        }
    }

    private <E extends Choice> void pick(List<E> options, E value, String none, Rectangle cell, Idea idea, BiConsumer<Idea, E> set) {
        Picker<E> picker = new Picker<>(options, Choice::getLabel, ChoiceField::iconOf, value == null ? List.of() : List.of(value), false);
        if (none != null) {
            picker.withNone(none);
        }
        picker.onChange(chosen -> save(idea, i -> set.accept(i, chosen.isEmpty() ? null : chosen.get(0)))).open(table, cell);
    }

    private void save(Idea idea, Consumer<Idea> edit) {
        window.run(() -> window.getApp().ideas().update(idea, edit));
    }

    @Override
    public JComponent getComponent() { return scroll; }

    @Override
    public Idea getFocused() {
        return table.isFocusOwner() && table.getSelectedRow() >= 0 ? model.ideas.get(table.getSelectedRow()) : null;
    }

    public void setSort(IdeaSort sort, boolean ascending) {
        this.sort = sort;
        this.ascending = ascending;
    }

    @Override
    public void show(List<Idea> ideas) {
        int row = table.getSelectedRow();
        model.ideas = ideas;
        model.fireTableDataChanged();
        if (row >= 0 && row < ideas.size()) {
            table.setRowSelectionInterval(row, row); // Keeps the place for people using the keyboard.
        }
        table.getTableHeader().repaint();
    }

    private static final class Model extends AbstractTableModel {

        private static final long serialVersionUID = 1L;
        private transient List<Idea> ideas = List.of();

        @Override
        public int getRowCount() { return ideas.size(); }

        @Override
        public int getColumnCount() { return Column.values().length; }

        @Override
        public String getColumnName(int column) { return Column.values()[column].title; }

        @Override
        public Object getValueAt(int row, int column) { return ideas.get(row); }
    }

    /** Draws one cell. Every cell gets the whole idea and picks what it needs. */
    private final class Cell extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;
        private final JCheckBox check = new JCheckBox();

        Cell() {
            Texts.plain(this);
            check.setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean isSelected, boolean hasFocus,
                int row, int columnIndex) {
            Idea idea = (Idea) value;
            Column column = Column.values()[columnIndex];
            super.getTableCellRendererComponent(source, "", false, false, row, columnIndex);
            setBackground(Theme.color(selection.contains(idea) ? "accentSoft" : isSelected ? "hover" : "content"));
            if (column == Column.CHECK) {
                check.setSelected(selection.contains(idea));
                check.setBackground(getBackground());
                check.setOpaque(true);
                return check;
            }
            setIcon(null);
            setIconTextGap(7);
            setFont(Theme.font(column == Column.TITLE ? Theme.BODY : Theme.SMALL + 0.5f));
            setForeground(Theme.color(column == Column.TITLE ? "text" : "secondary"));
            setHorizontalAlignment(column == Column.EFFORT ? RIGHT : LEFT);
            fill(idea, column);
            boolean isCut = getPreferredSize().width > source.getColumnModel().getColumn(columnIndex).getWidth();
            setToolTipText(isCut ? Texts.tip(getText()) : null);
            return this;
        }

        private void fill(Idea idea, Column column) {
            switch (column) {
                case KEY -> setText(idea.getKey());
                case TITLE -> setText(idea.getTitle());
                case STATUS -> showChoice(idea.getStatus());
                case PRIORITY -> {
                    showChoice(idea.getPriority());
                    setText(idea.getPriority() == Priority.NONE ? "" : getText());
                }
                case PLATFORM -> setText(idea.getPlatform() == null ? "" : idea.getPlatform().getLabel());
                case CATEGORY -> {
                    setText(idea.getCategory() == null ? "" : idea.getCategory().getName());
                    setIcon(idea.getCategory() == null ? null : ShapeIcon.dot(idea.getCategory()));
                }
                case DUE -> {
                    setText(idea.getDueDate() == null ? "" : Dates.day(idea.getDueDate()));
                    setForeground(Theme.color(idea.isOverdue(LocalDate.now()) ? "danger" : "secondary"));
                }
                case PUBLISH -> setText(idea.getPublishDate() == null ? "" : Dates.day(idea.getPublishDate()));
                case EFFORT -> setText(idea.getEffortHours() == null ? "" : idea.getEffortHours().toString());
                case UPDATED -> setText(Dates.ago(idea.getUpdatedAt()));
                default -> { }
            }
        }

        private void showChoice(Choice choice) {
            setText(choice.getLabel());
            setIcon(ChoiceField.iconOf(choice));
        }
    }

    /** Column headings with an arrow on the sorted one. */
    private final class Heading implements TableCellRenderer {

        private final JLabel label = Texts.muted("");

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean isSelected, boolean hasFocus,
                int row, int columnIndex) {
            Column column = Column.values()[columnIndex];
            boolean sorted = column.sort == sort;
            label.setText(column.title);
            label.setForeground(Theme.color(sorted ? "text" : "muted"));
            label.setIcon(sorted ? Icons.get(ascending ? "arrow-up" : "arrow-down", 12) : null);
            label.setHorizontalTextPosition(SwingConstants.LEFT);
            label.setHorizontalAlignment(column == Column.EFFORT ? SwingConstants.RIGHT : SwingConstants.LEFT);
            label.setIconTextGap(4);
            if (column == Column.CHECK) {
                label.setIcon(Icons.get("check", 12));
            }
            Panels.pad(label, 0, 8, 0, 8);
            return Panels.line(label, 0, 0, 1, 0);
        }
    }
}
