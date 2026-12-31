package com.contentvault.view.screen;

import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.ContentCollection;
import com.contentvault.model.Idea;
import com.contentvault.model.Resource;
import com.contentvault.model.VaultItem;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.dialog.LabelDialog;
import com.contentvault.view.idea.ItemIcons;
import com.contentvault.view.library.ResourceText;

/** One collection with its ideas and files, in an order chosen by hand. */
public class CollectionScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final transient ContentCollection collection;
    private final JPanel page = Panels.pad(Panels.column(20), 20, 24, 28, 24);

    public CollectionScreen(MainFrame window, ContentCollection collection) {
        super(window, collection.getName());
        this.collection = collection;
        if (canEdit()) {
            JButton[] add = new JButton[2];
            add[0] = Buttons.secondary("Add ideas", "plus", () -> pick(add[0], open(model().getExistingIdeas(), collection.getIdeas())));
            add[1] = Buttons.secondary("Add from library", "plus",
                    () -> pick(add[1], open(model().getResources().stream().filter(Resource::isActive).toList(), collection.getResources())));
            addAction(Buttons.icon("trash-2", "Delete this collection", () -> LabelDialog.delete(window, collection)));
            addAction(Buttons.icon("pencil", "Edit this collection", () -> new LabelDialog<>(window, collection).open()));
            addAction(add[0]);
            addAction(add[1]);
        }
        setContent(Panels.scroll(page));
    }

    /** What can still be added. */
    private static <T extends VaultItem> List<T> open(List<T> all, List<T> inside) {
        return all.stream().filter(item -> !inside.contains(item)).toList();
    }

    private <T extends VaultItem> void pick(JButton anchor, List<T> choices) {
        if (choices.isEmpty()) {
            window.toast("There is nothing left to add");
            return;
        }
        new Picker<>(choices, VaultItem::getTitle, ItemIcons::of, List.of(), false)
                .onChange(chosen -> window.run(() -> app.organization().addToCollection(collection, chosen))).open(anchor);
    }

    @Override
    public boolean isValidTarget() { return model().getCollections().contains(collection); }

    @Override
    protected void update() {
        List<Idea> ideas = VaultModel.withoutTrashed(collection.getIdeas());
        List<Resource> resources = VaultModel.withoutTrashed(collection.getResources());
        setTitle(collection.getName());
        setNote(CollectionsScreen.count(ideas.size(), "idea") + "  ·  " + CollectionsScreen.count(resources.size(), "resource"));
        page.removeAll();
        if (!collection.getDescription().isBlank()) {
            page.add(WrappedText.body(collection.getDescription()));
        }
        if (ideas.isEmpty() && resources.isEmpty()) {
            page.add(new EmptyState("layers", "Nothing in here yet", "Add ideas or files with the buttons at the top."));
        }
        if (!ideas.isEmpty()) {
            page.add(section("Ideas", ideas));
        }
        if (!resources.isEmpty()) {
            page.add(section("Resources", resources));
        }
        revalidate();
        repaint();
    }

    private JPanel section(String title, List<? extends VaultItem> items) {
        JPanel rows = Panels.column(0);
        for (VaultItem item : items) {
            rows.add(createRow(item, items.indexOf(item), items.size()));
        }
        return Panels.column(6, Texts.heading(title), rows);
    }

    private VaultRow createRow(VaultItem item, int place, int count) {
        VaultRow row = new VaultRow(item.getTitle(), () -> {
            if (item instanceof Idea idea) {
                window.openIdea(idea);
            } else {
                window.openResource((Resource) item);
            }
        });
        JLabel number = Texts.muted(String.valueOf(place + 1));
        number.setPreferredSize(new java.awt.Dimension(18, number.getPreferredSize().height));
        row.add(number);
        row.add(new JLabel(ItemIcons.of(item)));
        row.add(Texts.body(item.getTitle()), RowLayout.GROW);
        row.add(Texts.muted(item instanceof Idea idea ? idea.getStatus().getLabel() : ResourceText.summary((Resource) item)));
        if (canEdit()) {
            JButton up = Buttons.icon("chevron-up", "Move " + item.getTitle() + " up", () -> move(item, -1));
            JButton down = Buttons.icon("chevron-down", "Move " + item.getTitle() + " down", () -> move(item, 1));
            up.setEnabled(place > 0);
            down.setEnabled(place < count - 1);
            row.add(Panels.row(0, up, down, Buttons.icon("x", "Remove from this collection",
                    () -> window.run(() -> app.organization().removeFromCollection(collection, List.of(item))))));
        }
        return row;
    }

    private void move(VaultItem item, int step) {
        window.run(() -> app.organization().moveInCollection(collection, item, step));
    }
}
