package com.contentvault.view.screen;

import java.nio.file.Path;
import java.util.List;

import com.contentvault.model.Resource;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.FileDialogs;
import com.contentvault.view.dialog.ResourceDialog;
import com.contentvault.view.library.LibraryPanel;
import com.contentvault.view.library.Uploads;

/** Files, texts and links that can be used in any number of ideas. */
public class LibraryScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final LibraryPanel library;

    public LibraryScreen(MainFrame window) {
        super(window, "Content Library");
        library = new LibraryPanel(window, count -> setNote(count == 1 ? "1 item" : count + " items"));
        if (canEdit()) {
            addAction(Buttons.secondary("New text or link", "plus", this::create));
            addAction(Buttons.primary("Upload files", "upload", () -> upload(FileDialogs.chooseFiles(window, true))));
            Uploads.acceptDrops(this, this::upload);
        }
        setContent(library);
    }

    private void create() {
        ResourceDialog dialog = new ResourceDialog(window);
        if (dialog.open()) {
            select(dialog.getCreated());
        }
    }

    private void upload(List<Path> files) {
        Uploads.toLibrary(window, files, added -> {
            if (added.size() == 1) {
                select(added.get(0));
            }
        });
    }

    public void select(Resource resource) { library.select(resource); }

    @Override
    public void focusSearch() { library.getSearch().requestFocusInWindow(); }

    @Override
    protected void update() {
        library.refresh();
    }

    @Override
    public void leave() { library.flush(); }
}
