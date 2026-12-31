package com.contentvault.view.screen;

import java.util.List;

import javax.swing.JButton;
import javax.swing.JPanel;

import com.contentvault.model.VaultItem;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;

/** Deleted items. They can be restored until they are deleted for good. */
public class TrashScreen extends StoredItemsScreen {

    private static final long serialVersionUID = 1L;

    private final JButton empty = Buttons.danger("Empty trash", null, this::emptyTrash);

    public TrashScreen(MainFrame window) {
        super(window, "Trash");
        addAction(empty);
        addSelectionAction(Buttons.secondary("Restore", "rotate-ccw", () -> restore(getSelected())));
        addSelectionAction(Buttons.danger("Delete forever", null, () -> deleteForever(getSelected())));
    }

    @Override
    protected void update() {
        super.update();
        empty.setEnabled(canEdit() && !findItems().isEmpty());
    }

    @Override
    protected List<VaultItem> findItems() { return app.trash().getTrash(); }

    @Override
    protected String describe(VaultItem item) { return "Deleted " + Dates.inSentence(Dates.ago(item.getDeletedAt())); }

    @Override
    protected boolean opens() { return false; }

    @Override
    protected EmptyState createEmptyState() {
        return new EmptyState("trash-2", "The trash is empty", "Deleted items stay here until you remove them for good.");
    }

    @Override
    protected JPanel createActions(VaultItem item) {
        return Panels.row(2, Buttons.icon("rotate-ccw", "Restore", () -> restore(List.of(item))),
                Buttons.icon("x", "Delete forever", () -> deleteForever(List.of(item))));
    }

    private void restore(List<VaultItem> items) {
        if (window.run(() -> app.trash().restore(items))) {
            window.toast(items.size() == 1 ? "Restored \"" + items.get(0).getTitle() + "\"" : items.size() + " items restored");
        }
    }

    private void deleteForever(List<VaultItem> items) {
        String what = items.size() == 1 ? "\"" + items.get(0).getTitle() + "\"" : items.size() + " items";
        if (Dialogs.confirm(window, "Delete forever?", what + " will be deleted together with their files. This cannot be undone.", "Delete forever")) {
            window.runWithFiles(() -> app.trash().deleteForever(items));
        }
    }

    private void emptyTrash() {
        int count = findItems().size();
        if (Dialogs.confirm(window, "Empty the trash?", (count == 1 ? "1 item" : count + " items")
                + " will be deleted together with their files. This cannot be undone.", "Empty trash")) {
            window.runWithFiles(() -> app.trash().emptyTrash());
        }
    }
}
