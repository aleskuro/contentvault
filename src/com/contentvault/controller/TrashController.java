package com.contentvault.controller;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.contentvault.algorithm.LinearSearch;
import com.contentvault.algorithm.MergeSort;
import com.contentvault.model.Attachment;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.ItemKind;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.VaultItem;
import com.contentvault.util.ValidationException;

/** Archives, trashes, restores and permanently deletes ideas, resources and research. */
public class TrashController extends Controller {

    TrashController(AppContext app) {
        super(app);
    }

    /** Trashed items, latest first. */
    public List<VaultItem> getTrash() {
        return MergeSort.sort(LinearSearch.findAll(model().getAllItems(), VaultItem::isTrashed),
                Comparator.comparing(VaultItem::getDeletedAt).reversed());
    }

    public List<VaultItem> getArchive() {
        return MergeSort.sort(LinearSearch.findAll(model().getAllItems(), item -> item.isArchived() && !item.isTrashed()),
                Comparator.comparing(VaultItem::getUpdatedAt).reversed());
    }

    public void moveToTrash(List<? extends VaultItem> items) {
        LocalDateTime now = LocalDateTime.now();
        change(items, item -> item.setDeletedAt(now), "moved to trash", "Moved " + describe(items) + " to the trash");
    }

    public void restore(List<? extends VaultItem> items) {
        change(items, item -> item.setDeletedAt(null), "restored", "Restored " + describe(items));
    }

    public void archive(List<? extends VaultItem> items) {
        LocalDateTime now = LocalDateTime.now();
        change(items, item -> {
            if (item instanceof Idea idea) {
                idea.changeStatus(IdeaStatus.ARCHIVED);
            } else if (item instanceof Resource resource) {
                resource.setArchivedAt(now);
            } else if (item instanceof ResearchRecord record) {
                record.setArchivedAt(now);
            }
        }, "archived", "Archived " + describe(items));
    }

    /** Takes items out of the archive. Ideas return to the stage they were in. */
    public void unarchive(List<? extends VaultItem> items) {
        change(items, item -> {
            if (item instanceof Idea idea) {
                idea.changeStatus(idea.getStatusBeforeArchive());
            } else if (item instanceof Resource resource) {
                resource.setArchivedAt(null);
            } else if (item instanceof ResearchRecord record) {
                record.setArchivedAt(null);
            }
        }, "took out of the archive", "Took " + describe(items) + " out of the archive");
    }

    /**
     * Deletes trashed items for good, along with their files.
     *
     * @throws IOException when the records are gone but a file could not be removed
     */
    public void deleteForever(List<? extends VaultItem> items) throws IOException {
        requireEditor();
        List<Attachment> files = new ArrayList<>();
        inTransaction(() -> {
            for (VaultItem item : items) {
                if (!item.isTrashed()) {
                    throw new ValidationException("item", "Move \"" + item.getTitle() + "\" to the trash first");
                }
                if (item instanceof Idea idea) {
                    app.getIdeaDao().delete(idea);
                } else if (item instanceof Resource resource) {
                    app.getLibraryDao().delete(resource);
                    if (resource.getFile() != null) {
                        files.add(resource.getFile());
                    }
                } else if (item instanceof ResearchRecord record) {
                    app.getLibraryDao().delete(record);
                    files.addAll(record.getAttachments());
                }
                log(item, "permanently deleted", "");
            }
        });
        forget(items);
        model().getUndoStack().clear(); // Undo cannot bring these back.
        model().fireChanged();
        for (Attachment file : files) {
            app.getFiles().delete(file);
        }
    }

    /** Removes deleted items from memory, including every link that points at them. */
    private void forget(List<? extends VaultItem> items) {
        for (VaultItem item : items) {
            if (item instanceof Idea idea) {
                model().getRecentlyAdded().remove(idea);
                model().getRecentlyViewed().remove(idea);
            }
        }
        model().getIdeas().removeAll(items);
        model().getResources().removeAll(items);
        model().getResearch().removeAll(items);
        for (Idea idea : model().getIdeas()) {
            idea.getResources().removeAll(items);
            idea.getResearch().removeAll(items);
        }
        model().getLinks().removeIf(link -> items.contains(link.first()) || items.contains(link.second()));
        model().getEntries().removeIf(entry -> entry.getIdea() != null && items.contains(entry.getIdea()));
        model().getCollections().forEach(collection -> {
            collection.getIdeas().removeAll(items);
            collection.getResources().removeAll(items);
        });
    }

    public void emptyTrash() throws IOException {
        deleteForever(getTrash());
    }

    private static String describe(List<? extends VaultItem> items) {
        if (items.size() == 1) {
            return "\"" + items.get(0).getTitle() + "\"";
        }
        ItemKind kind = items.isEmpty() ? ItemKind.IDEA : items.get(0).getKind();
        boolean sameKind = items.stream().allMatch(item -> item.getKind() == kind);
        return sameKind ? count(items.size(), kind) : items.size() + " items";
    }
}
