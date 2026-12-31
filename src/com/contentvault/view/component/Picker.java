package com.contentvault.view.component;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.AbstractAction;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;

import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/**
 * A searchable list in a popover, for choosing one or several values. Used
 * for every property, filter and link in the program.
 */
public class Picker<T> {

    private static final int ROW_HEIGHT = 30;
    private static final int VISIBLE_ROWS = 9;
    /** Short lists are quicker to read than to search. */
    private static final int SEARCH_FROM = 8;

    /** One row: a value, "none" (null), or the offer to create a new value. */
    private record Row<T>(T value, String text, boolean creates) {
    }

    private final List<T> options;
    private final Function<T, String> name;
    private final Function<T, Icon> icon;
    private final Set<T> chosen = new LinkedHashSet<>();
    private final boolean multiple;
    private String noneText;
    private Function<String, T> creator;
    private Consumer<List<T>> whenChanged = values -> { };
    private Runnable whenClosed;

    private final DefaultListModel<Row<T>> rows = new DefaultListModel<>();
    private final JList<Row<T>> list = new JList<>(rows);
    private final JTextField search = new JTextField();
    private Popover popover;

    public Picker(List<T> options, Function<T, String> name, Function<T, Icon> icon, List<T> chosen, boolean multiple) {
        this.options = new ArrayList<>(options);
        this.name = name;
        this.icon = icon;
        this.chosen.addAll(chosen);
        this.multiple = multiple;
    }

    /** Adds a first row that clears the choice. */
    public Picker<T> withNone(String text) {
        noneText = text;
        return this;
    }

    /** Offers to create what was typed when nothing has that name. The function may return null if that fails. */
    public Picker<T> withCreator(Function<String, T> create) {
        creator = create;
        return this;
    }

    /** Runs after every choice, with all chosen values. */
    public Picker<T> onChange(Consumer<List<T>> listener) {
        whenChanged = listener;
        return this;
    }

    /** Runs when the list closes, whether or not something was chosen. */
    public Picker<T> whenClosed(Runnable listener) {
        whenClosed = listener;
        return this;
    }

    public void open(JComponent anchor) {
        open(anchor, new Rectangle(0, 0, anchor.getWidth(), anchor.getHeight()));
    }

    public void open(JComponent anchor, Rectangle part) {
        boolean searchable = options.size() >= SEARCH_FROM || creator != null;
        list.setCellRenderer(new RowRenderer());
        list.setFixedCellHeight(ROW_HEIGHT);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(Theme.color("card"));
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) { chooseAt(event); }
        });
        list.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) { list.setSelectedIndex(list.locationToIndex(event.getPoint())); }
        });
        fill();

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        int widest = Math.min(320, Math.max(200, list.getPreferredSize().width + 16));
        int lines = Math.max(1, Math.min(VISIBLE_ROWS, options.size() + (noneText == null ? 0 : 1)));
        scroll.setPreferredSize(new Dimension(Math.max(widest, Math.min(320, part.width)), lines * ROW_HEIGHT));

        JPanel content = Panels.with(new BorderLayout(0, 6), scroll);
        Panels.pad(content, 6, 6, 6, 6);
        if (searchable) {
            search.putClientProperty("JTextField.placeholderText", creator == null ? "Search" : options.isEmpty() ? "Type a new name" : "Search or create");
            search.getAccessibleContext().setAccessibleName("Search the list");
            Fields.onType(search, this::fill);
            content.add(search, BorderLayout.NORTH);
        }
        JComponent focus = searchable ? search : list;
        bindKeys(focus);
        popover = Popover.open(anchor, part, content, focus, whenClosed);
    }

    private void bindKeys(JComponent target) {
        bind(target, KeyEvent.VK_DOWN, () -> moveSelection(1));
        bind(target, KeyEvent.VK_UP, () -> moveSelection(-1));
        bind(target, KeyEvent.VK_ENTER, () -> choose(list.getSelectedValue()));
    }

    private static void bind(JComponent target, int key, Runnable action) {
        target.getInputMap().put(KeyStroke.getKeyStroke(key, 0), "picker" + key);
        target.getActionMap().put("picker" + key, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) { action.run(); }
        });
    }

    private void moveSelection(int step) {
        if (!rows.isEmpty()) {
            int next = Math.floorMod(list.getSelectedIndex() + step, rows.size());
            list.setSelectedIndex(next);
            list.ensureIndexIsVisible(next);
        }
    }

    /** Shows the options that contain the search text. */
    private void fill() {
        String text = search.getText().trim();
        rows.clear();
        if (noneText != null && text.isEmpty()) {
            rows.addElement(new Row<>(null, noneText, false));
        }
        boolean exact = false;
        for (T option : options) {
            String label = name.apply(option);
            exact |= label.equalsIgnoreCase(text);
            if (label.toLowerCase().contains(text.toLowerCase())) {
                rows.addElement(new Row<>(option, label, false));
            }
        }
        if (creator != null && !text.isEmpty() && !exact) {
            rows.addElement(new Row<>(null, text, true));
        }
        if (!rows.isEmpty()) {
            list.setSelectedIndex(text.isEmpty() ? firstChosenIndex() : 0);
        }
    }

    private int firstChosenIndex() {
        for (int i = 0; i < rows.size(); i++) {
            if (!multiple && isChosen(rows.get(i))) {
                return i;
            }
        }
        return 0;
    }

    private boolean isChosen(Row<T> row) {
        return !row.creates() && (row.value() == null ? chosen.isEmpty() : chosen.contains(row.value()));
    }

    private void chooseAt(MouseEvent event) {
        int index = list.locationToIndex(event.getPoint());
        if (index >= 0 && list.getCellBounds(index, index).contains(event.getPoint())) {
            choose(rows.get(index));
        }
    }

    private void choose(Row<T> row) {
        if (row == null) {
            return;
        }
        T value = row.value();
        if (row.creates()) {
            value = creator.apply(row.text());
            if (value == null) {
                return;
            }
            options.add(value);
        }
        if (value == null) {
            chosen.clear();
        } else if (!multiple) {
            chosen.clear();
            chosen.add(value);
        } else if (!chosen.remove(value)) {
            chosen.add(value);
        }
        List<T> result = new ArrayList<>(chosen);
        if (multiple) {
            whenChanged.accept(result);
            if (!search.getText().isEmpty()) {
                search.setText("");
            }
            list.repaint();
        } else {
            popover.close(); // First, because the change may rebuild the screen behind it.
            whenChanged.accept(result);
        }
    }

    /** Draws a check mark, the icon and the name. */
    private final class RowRenderer extends JPanel implements javax.swing.ListCellRenderer<Row<T>> {

        private static final long serialVersionUID = 1L;
        private final JLabel text = Texts.body("");
        private final JLabel check = new JLabel();

        RowRenderer() {
            super(new RowLayout(8));
            add(text, RowLayout.GROW);
            add(check);
            Panels.pad(this, 0, 8, 0, 8);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Row<T>> source, Row<T> row, int index,
                boolean isSelected, boolean hasFocus) {
            text.setText(row.creates() ? "Create \"" + row.text() + "\"" : row.text());
            text.setIcon(row.creates() ? Icons.get("plus", 14) : row.value() == null ? null : icon.apply(row.value()));
            text.setIconTextGap(8);
            text.setForeground(Theme.color(row.value() == null && !row.creates() ? "muted" : "text"));
            check.setIcon(isChosen(row) ? Icons.get("check", 14, Theme.color("accent")) : null);
            setBackground(isSelected ? Theme.color("hover") : Theme.color("card"));
            return this;
        }
    }
}
