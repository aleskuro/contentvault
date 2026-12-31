package com.contentvault.view.settings;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Category;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.Label;
import com.contentvault.model.Topic;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.LabelDialog;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** Manages one kind of label, such as categories or tags. */
class LabelSection<T extends Label> extends SettingsSection {

    private static final long serialVersionUID = 1L;

    private final transient Supplier<List<T>> labels;
    private final transient java.util.function.BiConsumer<IdeaFilter, T> filter;
    private final JPanel rows = Panels.column(0);
    private final String kind;

    /**
     * @param create makes an empty label for the "New" button
     * @param filter sets up a filter for the ideas that use a label
     */
    LabelSection(MainFrame window, String title, String hint, Supplier<List<T>> labels, Supplier<T> create,
            java.util.function.BiConsumer<IdeaFilter, T> filter) {
        super(window, title, hint);
        this.labels = labels;
        this.filter = filter;
        kind = create.get().getKindName().toLowerCase();
        if (canEdit()) {
            JButton add = Buttons.primary("New " + kind, "plus", () -> new LabelDialog<>(window, create.get()).open());
            add(Panels.wrap(0, add));
        }
        add(rows);
    }

    @Override
    void refresh() {
        List<T> all = labels.get();
        rows.removeAll();
        if (all.isEmpty()) {
            rows.add(Texts.muted("Nothing here yet. You can also create one while you edit an idea."));
        }
        for (T label : all) {
            rows.add(createRow(label, all.indexOf(label), all.size()));
        }
        revalidate();
        repaint();
    }

    private VaultRow createRow(T label, int place, int count) {
        Consumer<IdeaFilter> setup = ideas -> filter.accept(ideas, label);
        VaultRow row = new VaultRow(label.getName(), () -> window.openIdeas(setup));
        boolean nested = label instanceof Topic topic && topic.isSubtopic();
        Panels.pad(row, 4, nested ? 32 : 10, 4, 6);
        row.add(new JLabel(label instanceof Category category
                ? Icons.get(category.getIcon(), 16, Theme.color(category.getColor())) : ShapeIcon.dot(label)));
        JPanel text = Panels.with(new RowLayout(10));
        text.add(Texts.body(label.getName()));
        text.add(Texts.muted(label.getDescription()), RowLayout.GROW);
        row.add(text, RowLayout.GROW);
        int uses = app.getModel().countActiveIdeas(label);
        row.add(Texts.muted(uses == 1 ? "1 idea" : uses + " ideas"));
        if (canEdit()) {
            JPanel actions = Panels.row(0);
            if (label instanceof Category category) {
                JButton up = Buttons.icon("chevron-up", "Move " + label.getName() + " up", () -> window.run(() -> app.organization().moveCategory(category, -1)));
                JButton down = Buttons.icon("chevron-down", "Move " + label.getName() + " down", () -> window.run(() -> app.organization().moveCategory(category, 1)));
                up.setEnabled(place > 0);
                down.setEnabled(place < count - 1);
                actions.add(up);
                actions.add(down);
            }
            actions.add(Buttons.icon("pencil", "Edit " + label.getName(), () -> new LabelDialog<>(window, label).open()));
            actions.add(Buttons.icon("trash-2", "Delete " + label.getName(), () -> LabelDialog.delete(window, label)));
            row.add(actions);
        }
        return row;
    }
}
