package com.contentvault.model;

import java.util.Comparator;
import java.util.function.Function;

/** The ways a list of ideas can be ordered. */
public enum IdeaSort implements Choice {
    UPDATED("Last updated", Idea::getUpdatedAt, false),
    CREATED("Date added", Idea::getCreatedAt, false),
    TITLE("Title", idea -> idea.getTitle().toLowerCase(), true),
    PRIORITY("Priority", Idea::getPriority, false),
    STATUS("Status", Idea::getStatus, true),
    DUE_DATE("Due date", Idea::getDueDate, true),
    PUBLISH_DATE("Publication date", Idea::getPublishDate, true),
    EFFORT("Effort", Idea::getEffortHours, false),
    CATEGORY("Category", idea -> idea.getCategory() == null ? null : idea.getCategory().getName().toLowerCase(), true),
    PLATFORM("Platform", idea -> idea.getPlatform() == null ? null : idea.getPlatform().getLabel(), true),
    NUMBER("ID", Idea::getNumber, false);

    private final String label;
    private final Function<Idea, Comparable<Object>> key;
    private final boolean ascendingFirst;

    @SuppressWarnings("unchecked")
    <K extends Comparable<? super K>> IdeaSort(String label, Function<Idea, K> key, boolean ascendingFirst) {
        this.label = label;
        this.key = idea -> (Comparable<Object>) key.apply(idea);
        this.ascendingFirst = ascendingFirst;
    }

    @Override
    public String getLabel() { return label; }

    /** The direction that makes most sense when someone first picks this order. */
    public boolean isAscendingFirst() { return ascendingFirst; }

    /** Ideas without a value go last in both directions, so blanks never hide the useful rows. */
    public Comparator<Idea> comparator(boolean ascending) {
        return (a, b) -> {
            Comparable<Object> left = key.apply(a);
            Comparable<Object> right = key.apply(b);
            if (left == null || right == null) {
                return Boolean.compare(left == null, right == null);
            }
            int result = left.compareTo(right);
            return ascending ? result : -result;
        };
    }
}
