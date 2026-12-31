package com.contentvault.view.idea;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Campaign;
import com.contentvault.model.Category;
import com.contentvault.model.Choice;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Label;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.Tag;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.MonthPicker;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.Popover;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrapLayout;
import com.contentvault.view.theme.Theme;

/** Changes all ticked ideas at once. Only visible while something is ticked. */
public class BulkBar extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient MainFrame window;
    private final transient Selection selection;
    private final JLabel count = Texts.strong("");

    /** @param export opens the export menu next to a button */
    public BulkBar(MainFrame window, Selection selection, Consumer<JButton> export) {
        super(new WrapLayout(2, 2));
        this.window = window;
        this.selection = selection;
        setBackground(Theme.color("accentSoft"));
        Panels.pad(this, 7, 24, 7, 24);
        add(Panels.pad(count, 6, 0, 6, 10));
        VaultModel model = window.getApp().getModel();
        add(button("Status", "square-kanban", anchor -> choose(anchor, List.of(IdeaStatus.values()), null, (idea, status) -> idea.changeStatus(status))));
        add(button("Priority", "flag", anchor -> choose(anchor, List.of(Priority.values()), null, Idea::setPriority)));
        add(button("Platform", "globe", anchor -> choose(anchor, List.of(Platform.values()), "No platform", Idea::setPlatform)));
        add(button("Category", "folder", anchor -> labels(anchor, model.getCategories(), Category::new, "No category", category ->
                update(idea -> idea.setCategory(category)))));
        add(button("Add tag", "tag", anchor -> labels(anchor, model.getTags(), Tag::new, null, tag -> update(idea -> {
            if (!idea.getTags().contains(tag)) {
                idea.getTags().add(tag);
            }
        }))));
        add(button("Due date", "clock", this::chooseDueDate));
        add(button("Collection", "layers", anchor -> labels(anchor, model.getCollections(), ContentCollection::new, null, collection ->
                window.runWithUndo("Added to " + collection.getName(), () -> window.getApp().organization().addToCollection(collection, selection.toList())))));
        add(button("Campaign", "megaphone", anchor -> labels(anchor, model.getCampaigns(), Campaign::new, null, campaign ->
                window.runWithUndo("Added to " + campaign.getName(), () -> window.getApp().organization().addToCampaign(campaign, selection.toList())))));
        add(button("Duplicate", "copy", anchor -> IdeaMenu.duplicate(window, selection.toList())));
        add(button("Export", "download", export));
        add(button("Archive", "archive", anchor -> IdeaMenu.archive(window, selection.toList())));
        add(button("Trash", "trash-2", anchor -> window.moveToTrash(selection.toList())));
        add(Buttons.quiet("Clear", "x", selection::clear));
        setVisible(false);
    }

    private static JButton button(String text, String icon, Consumer<JButton> action) {
        JButton[] button = new JButton[1];
        button[0] = Buttons.quiet(text, icon, () -> action.accept(button[0]));
        button[0].setFont(Theme.font(Theme.SMALL));
        return button[0];
    }

    public void refresh() {
        count.setText(selection.size() + " selected");
        setVisible(selection.size() > 0);
    }

    private <E extends Choice> void choose(JButton anchor, List<E> options, String none, java.util.function.BiConsumer<Idea, E> set) {
        Picker<E> picker = new Picker<>(options, Choice::getLabel, ChoiceField::iconOf, List.of(), false);
        if (none != null) {
            picker.withNone(none);
        }
        picker.onChange(chosen -> update(idea -> set.accept(idea, chosen.isEmpty() ? null : chosen.get(0)))).open(anchor);
    }

    /** @param blank makes the label when someone types a new name */
    private <L extends Label> void labels(JButton anchor, List<L> options, Supplier<L> blank, String none, Consumer<L> action) {
        Picker<L> picker = new Picker<>(options, Label::getName, ShapeIcon::dot, List.of(), false).withCreator(IdeaFields.creator(window, blank));
        if (none != null) {
            picker.withNone(none);
        }
        picker.onChange(chosen -> action.accept(chosen.isEmpty() ? null : chosen.get(0))).open(anchor);
    }

    private void chooseDueDate(JButton anchor) {
        Popover[] popover = new Popover[1];
        MonthPicker picker = new MonthPicker(null, date -> {
            popover[0].close();
            update(idea -> idea.setDueDate(date));
        });
        popover[0] = Popover.open(anchor, picker, picker, null);
    }

    private void update(Consumer<Idea> edit) {
        window.runWithUndo("Changed " + selection.size() + (selection.size() == 1 ? " idea" : " ideas"),
                () -> window.getApp().ideas().updateAll(selection.toList(), edit));
    }
}
