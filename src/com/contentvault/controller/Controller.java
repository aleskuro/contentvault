package com.contentvault.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.contentvault.model.ActivityLog;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.ItemKind;
import com.contentvault.model.Label;
import com.contentvault.model.Resource;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Role;
import com.contentvault.model.VaultItem;
import com.contentvault.model.VaultModel;
import com.contentvault.structure.Change;
import com.contentvault.util.AccessDeniedException;
import com.contentvault.util.ValidationException;
import com.contentvault.util.Validator;

/** What all controllers share: permission checks, history, and one safe way to change items. */
abstract class Controller {

    /** Repeated edits to the same field within this time count as one line of history. */
    private static final int MERGE_MINUTES = 10;

    protected final AppContext app;

    Controller(AppContext app) {
        this.app = app;
    }

    protected VaultModel model() {
        return app.getModel();
    }

    protected int workspaceId() {
        return model().getWorkspace().getId();
    }

    protected int userId() {
        return app.getUser().getId();
    }

    protected void inTransaction(Runnable work) {
        app.getDatabase().inTransaction(work);
    }

    /**
     * Changes objects in memory and saves them as one step. If any part fails,
     * the objects are put back, so people never see a change that is not saved.
     */
    protected void inTransaction(Runnable work, Runnable putBack) {
        try {
            inTransaction(work);
        } catch (RuntimeException problem) {
            putBack.run();
            throw problem;
        }
    }

    // Permissions

    protected void requireEditor() {
        if (!model().getWorkspace().getRole().canEdit()) {
            throw new AccessDeniedException("You can view this workspace but not change it");
        }
    }

    protected void requireOwner() {
        if (model().getWorkspace().getRole() != Role.OWNER) {
            throw new AccessDeniedException("Only a workspace owner can do that");
        }
    }

    // History

    protected void log(VaultItem item, String action, String details) {
        log(item.getKind().name(), item.getId(), item.getTitle(), action, details);
    }

    protected void log(Label label, String action, String details) {
        log(label.getKindName().toUpperCase(), label.getId(), label.getName(), action, details);
    }

    private void log(String type, int id, String title, String action, String details) {
        if (continueLatestEntry(type, id, title, action, details)) {
            return;
        }
        ActivityLog log = new ActivityLog();
        log.setEntityType(type);
        log.setEntityId(id);
        log.setEntityTitle(title);
        log.setAction(action);
        log.setDetails(details);
        log.setActorName(app.getUser().getName());
        app.getPlanningDao().insert(log, workspaceId(), userId());
        app.getDatabase().afterCommit(() -> model().addActivity(log));
    }

    /** While someone types, autosave runs often. This keeps it to one entry instead of dozens. */
    private boolean continueLatestEntry(String type, int id, String title, String action, String details) {
        ActivityLog latest = model().getActivity().peekFirst();
        boolean sameEdit = latest != null && action.equals("updated") && latest.getAction().equals(action)
                && latest.getEntityType().equals(type) && latest.getEntityId() == id
                && latest.getDetails().equals(details) && latest.getActorName().equals(app.getUser().getName())
                && latest.getUpdatedAt().isAfter(LocalDateTime.now().minusMinutes(MERGE_MINUTES));
        if (sameEdit) {
            LocalDateTime now = LocalDateTime.now();
            app.getPlanningDao().continueActivity(latest, title, now);
            app.getDatabase().afterCommit(() -> {
                latest.setEntityTitle(title);
                latest.setUpdatedAt(now);
            });
        }
        return sameEdit;
    }

    // Changing items

    /** Writes an item to the table it belongs in. */
    protected void save(VaultItem item) {
        if (item instanceof Idea idea) {
            app.getIdeaDao().update(idea);
        } else if (item instanceof Resource resource) {
            app.getLibraryDao().update(resource);
        } else if (item instanceof ResearchRecord record) {
            app.getLibraryDao().update(record);
        }
    }

    /**
     * Applies an edit to one or more items. All of them are checked and saved
     * together. If any fails, every item goes back to how it was.
     *
     * @param action   past-tense verb for the history, or null to describe what changed
     * @param undoText what to call this in the Undo message
     */
    protected <T extends VaultItem> void change(List<T> items, Consumer<? super T> edit, String action, String undoText) {
        change(items, edit, action, undoText, false);
    }

    /** Saves text while someone types. A burst of typing in one field becomes a single undo step. */
    protected <T extends VaultItem> void changeText(T item, Consumer<? super T> edit) {
        change(List.of(item), edit, null, "Edited " + item.getTypeLabel(), true);
    }

    private <T extends VaultItem> void change(List<T> items, Consumer<? super T> edit, String action, String undoText, boolean typing) {
        requireEditor();
        List<VaultItem> before = snapshots(items);
        List<String> changes = new ArrayList<>();
        try {
            // Last to first, because an idea that changes status goes to the top of
            // its new column. This way the items keep their order there.
            for (int i = items.size() - 1; i >= 0; i--) {
                T item = items.get(i);
                if (item.isTrashed() && action == null) {
                    throw new ValidationException("item", "\"" + item.getTitle() + "\" is in the trash. Restore it before changing it.");
                }
                edit.accept(item);
                placeInColumn(item, before.get(i));
                validate(item);
            }
            inTransaction(() -> {
                for (int i = 0; i < items.size(); i++) {
                    String details = action == null ? ChangeDescriber.describe(before.get(i), items.get(i)) : "";
                    if (action == null && details.isEmpty()) {
                        continue;
                    }
                    items.get(i).touch();
                    save(items.get(i));
                    log(items.get(i), action == null ? "updated" : action, details);
                    changes.add(details);
                }
            });
        } catch (RuntimeException problem) {
            restore(items, before);
            throw problem;
        }
        if (changes.isEmpty()) {
            return;
        }
        String typedField = typing ? changes.get(0) : null;
        if (!(typing && model().getUndoStack().peek() instanceof ItemsChange latest && latest.continues(items, typedField))) {
            model().getUndoStack().push(new ItemsChange(undoText, new ArrayList<>(items), before, snapshots(items), typedField));
        }
        model().fireChanged();
    }

    private void placeInColumn(VaultItem item, VaultItem before) {
        if (item instanceof Idea idea && before instanceof Idea old
                && (idea.getStatus() != old.getStatus() || idea.isTrashed() != old.isTrashed())
                && idea.getPosition() == old.getPosition()) {
            idea.setPosition(topOfColumn(idea.getStatus(), idea));
        }
    }

    protected double topOfColumn(IdeaStatus status, Idea except) {
        double top = 1;
        for (Idea other : model().getIdeas()) {
            if (other != except && other.getStatus() == status && !other.isTrashed()) {
                top = Math.min(top, other.getPosition());
            }
        }
        return top - 1;
    }

    /** Rules that every saved item must meet. */
    protected void validate(VaultItem item) {
        Validator validator = new Validator();
        item.setTitle(validator.required(item.getTitle(), "title", "Title", 300));
        if (item instanceof Idea idea) {
            validator.check(idea.getPublishTime() == null || idea.getPublishDate() != null, "publishTime",
                    "Choose a publication date before setting a time");
            validator.check(idea.getEffortHours() == null || idea.getEffortHours() >= 0, "effort", "Effort cannot be negative");
        } else if (item instanceof Resource resource) {
            resource.setUrl(validator.webAddress(resource.getUrl(), "url", resource.getType().isLink()));
        } else if (item instanceof ResearchRecord record) {
            record.setUrl(validator.webAddress(record.getUrl(), "url", false));
        }
        validator.throwIfInvalid();
    }

    protected static List<VaultItem> snapshots(List<? extends VaultItem> items) {
        List<VaultItem> copies = new ArrayList<>();
        for (VaultItem item : items) {
            copies.add(item.snapshot());
        }
        return copies;
    }

    private static void restore(List<? extends VaultItem> items, List<VaultItem> snapshots) {
        for (int i = 0; i < items.size(); i++) {
            items.get(i).restoreFrom(snapshots.get(i));
        }
    }

    protected static String count(int number, ItemKind kind) {
        return switch (kind) {
            case IDEA -> number == 1 ? "1 idea" : number + " ideas";
            case RESOURCE -> number == 1 ? "1 resource" : number + " resources";
            case RESEARCH -> number == 1 ? "1 research record" : number + " research records";
        };
    }

    /** An edit on the undo stack. Holds each item's state before and after. */
    private final class ItemsChange implements Change {

        private final String description;
        private final List<VaultItem> items;
        private final List<VaultItem> before;
        private List<VaultItem> after;
        /** Which text was being typed, or null for any other kind of change. */
        private final String typedField;

        ItemsChange(String description, List<VaultItem> items, List<VaultItem> before, List<VaultItem> after, String typedField) {
            this.description = description;
            this.items = items;
            this.before = before;
            this.after = after;
            this.typedField = typedField;
        }

        /** Joins more typing in the same field to this change. Returns false when it is something else. */
        boolean continues(List<? extends VaultItem> others, String field) {
            boolean same = field.equals(typedField) && items.equals(others)
                    && after.get(0).getUpdatedAt().isAfter(LocalDateTime.now().minusMinutes(MERGE_MINUTES));
            if (same) {
                after = snapshots(items);
            }
            return same;
        }

        @Override
        public String getDescription() { return description; }

        @Override
        public void undo() { apply(before, "undid a change to"); }

        @Override
        public void redo() { apply(after, "redid a change to"); }

        private void apply(List<VaultItem> state, String action) {
            requireEditor();
            List<VaultItem> current = snapshots(items);
            restore(items, state);
            try {
                inTransaction(() -> {
                    for (VaultItem item : items) {
                        save(item);
                        log(item, action, "");
                    }
                });
            } catch (RuntimeException problem) {
                restore(items, current);
                throw problem;
            }
            model().fireChanged();
        }
    }
}
