package com.contentvault.view.screen;

import java.util.List;

import javax.swing.JPanel;

import com.contentvault.model.VaultItem;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;

/** Finished or paused items that should not get in the way but must not be lost. */
public class ArchiveScreen extends StoredItemsScreen {

    private static final long serialVersionUID = 1L;

    public ArchiveScreen(MainFrame window) {
        super(window, "Archive");
        addSelectionAction(Buttons.secondary("Take out of the archive", "archive-restore", () -> unarchive(getSelected())));
        addSelectionAction(Buttons.secondary("Trash", "trash-2", () -> trash(getSelected())));
    }

    @Override
    protected List<VaultItem> findItems() { return app.trash().getArchive(); }

    @Override
    protected String describe(VaultItem item) { return "Changed " + Dates.inSentence(Dates.ago(item.getUpdatedAt())); }

    @Override
    protected boolean opens() { return true; }

    @Override
    protected EmptyState createEmptyState() {
        return new EmptyState("archive", "The archive is empty", "Archive ideas, files and research you want to keep out of sight.\nThey stay searchable here.");
    }

    @Override
    protected JPanel createActions(VaultItem item) {
        return Panels.row(2, Buttons.icon("archive-restore", "Take out of the archive", () -> unarchive(List.of(item))),
                Buttons.icon("trash-2", "Move to the trash", () -> trash(List.of(item))));
    }

    private void unarchive(List<VaultItem> items) {
        window.runWithUndo(items.size() == 1 ? "Taken out of the archive" : items.size() + " items taken out of the archive",
                () -> app.trash().unarchive(items));
    }

    private void trash(List<VaultItem> items) {
        window.runWithUndo(items.size() == 1 ? "Moved to the trash" : items.size() + " items moved to the trash",
                () -> app.trash().moveToTrash(items));
    }
}
