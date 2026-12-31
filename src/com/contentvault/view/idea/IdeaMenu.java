package com.contentvault.view.idea;

import java.awt.Component;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.Icon;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;

import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Priority;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.dialog.IdeaDialog;
import com.contentvault.view.dialog.TemplateDialog;
import com.contentvault.view.theme.Icons;

/** The menu behind the right mouse button and the "more" button of an idea. */
public final class IdeaMenu {

    private IdeaMenu() {
    }

    public static void show(MainFrame window, Idea idea, Component invoker, int x, int y) {
        create(window, idea).show(invoker, x, y);
    }

    /** The items are only created when the menu opens, because a page can show a hundred ideas. */
    public static JPopupMenu create(MainFrame window, Idea idea) {
        return new JPopupMenu() {
            private static final long serialVersionUID = 1L;

            @Override
            public void show(Component invoker, int x, int y) {
                removeAll();
                fill(window, idea, this);
                super.show(invoker, x, y);
            }
        };
    }

    private static void fill(MainFrame window, Idea idea, JPopupMenu menu) {
        boolean canEdit = window.canEdit();
        if (!window.shows(idea)) {
            menu.add(item("Open", Icons.get("external-link", 14), "ENTER", () -> window.openIdea(idea)));
        }
        JMenuItem edit = item("Edit details…", Icons.get("pencil", 14), null, () -> IdeaDialog.edit(window, idea).open());
        edit.setEnabled(canEdit);
        menu.add(edit);
        JMenu status = new JMenu("Move to");
        status.setIcon(Icons.get("square-kanban", 14));
        for (IdeaStatus option : IdeaStatus.values()) {
            JMenuItem item = item(option.getLabel(), ShapeIcon.status(option), null, () -> window.changeStatus(idea, option));
            item.setEnabled(option != idea.getStatus());
            status.add(item);
        }
        JMenu priority = new JMenu("Priority");
        priority.setIcon(Icons.get("flag", 14));
        for (Priority option : Priority.values()) {
            JMenuItem item = item(option.getLabel(), ShapeIcon.priority(option), null, () -> update(window, idea, i -> i.setPriority(option)));
            item.setEnabled(option != idea.getPriority());
            priority.add(item);
        }
        status.setEnabled(canEdit);
        priority.setEnabled(canEdit);
        menu.add(status);
        menu.add(priority);
        menu.addSeparator();

        JMenuItem duplicate = item("Duplicate", Icons.get("copy", 14), "ctrl D", () -> duplicate(window, List.of(idea)));
        JMenuItem template = item("Save as template…", Icons.get("layout-template", 14), null,
                () -> TemplateDialog.fromIdea(window, idea).open());
        JMenuItem archive = idea.isArchived()
                ? item("Take out of the archive", Icons.get("archive-restore", 14), null, () -> unarchive(window, idea))
                : item("Archive", Icons.get("archive", 14), null, () -> archive(window, List.of(idea)));
        JMenuItem trash = item("Move to trash", Icons.get("trash-2", 14), "DELETE", () -> window.moveToTrash(List.of(idea)));
        for (JMenuItem item : List.of(duplicate, template, archive, trash)) {
            item.setEnabled(canEdit);
            menu.add(item);
        }
    }

    private static JMenuItem item(String text, Icon icon, String key, Runnable action) {
        JMenuItem item = new JMenuItem(text, icon);
        if (key != null) {
            item.setAccelerator(KeyStroke.getKeyStroke(key)); // Shown as a hint. The lists handle the keys.
        }
        item.addActionListener(event -> action.run());
        return item;
    }

    private static void update(MainFrame window, Idea idea, Consumer<Idea> edit) {
        window.run(() -> window.getApp().ideas().update(idea, edit));
    }

    public static void duplicate(MainFrame window, List<Idea> ideas) {
        window.run(() -> {
            List<Idea> copies = window.getApp().ideas().duplicate(ideas);
            if (copies.size() == 1) {
                window.toastWithAction("Duplicated as " + copies.get(0).getKey(), "Open", () -> window.openIdea(copies.get(0)));
            } else {
                window.toast(copies.size() + " ideas duplicated");
            }
        });
    }

    public static void archive(MainFrame window, List<Idea> ideas) {
        window.runWithUndo(ideas.size() == 1 ? "Moved to the archive" : ideas.size() + " ideas archived",
                () -> window.getApp().trash().archive(ideas));
    }

    private static void unarchive(MainFrame window, Idea idea) {
        window.runWithUndo("Back in " + idea.getStatusBeforeArchive().getLabel(), () -> window.getApp().trash().unarchive(List.of(idea)));
    }
}
