package com.contentvault.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Parent of ideas, resources and research records. These share a title, a
 * description and tags, and all of them can be archived, trashed and searched.
 */
public abstract class VaultItem extends BaseEntity {

    private String title = "";
    private String description = "";
    private final List<Tag> tags = new ArrayList<>();
    private LocalDateTime deletedAt;

    public abstract ItemKind getKind();

    /** A short note about what this is, such as "CV-12" or "Article". */
    public abstract String getTypeLabel();

    public abstract boolean isArchived();

    /** All the text a search should look through, apart from the title. */
    public abstract List<SearchField> getSearchFields();

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<Tag> getTags() { return tags; }
    public void setTags(List<Tag> newTags) { replace(tags, newTags); }

    /** When the item was moved to the trash, or null if it is not there. */
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }

    public boolean isTrashed() { return deletedAt != null; }

    /** True for items that belong in the normal lists. */
    public boolean isActive() { return !isTrashed() && !isArchived(); }

    /** Makes a copy of the current state, used for undo and for change history. */
    public abstract VaultItem snapshot();

    /** Goes back to the state in a snapshot of this same item. */
    public abstract void restoreFrom(VaultItem snapshot);

    protected void copyItemStateFrom(VaultItem other) {
        title = other.title;
        description = other.description;
        deletedAt = other.deletedAt;
        setTags(other.tags);
        setCreatedAt(other.getCreatedAt());
        setUpdatedAt(other.getUpdatedAt());
    }

    /** Replaces a list's contents, even when both arguments are the same list. */
    protected static <T> void replace(List<T> target, List<T> source) {
        List<T> copy = new ArrayList<>(source);
        target.clear();
        target.addAll(copy);
    }

    protected static String tagNames(List<Tag> tags) {
        List<String> names = new ArrayList<>();
        for (Tag tag : tags) {
            names.add(tag.getName());
        }
        return String.join(", ", names);
    }

    @Override
    public String toString() { return title; }
}
