package com.contentvault.model;

/** Kinds of calendar entry other than an idea's own publication date. */
public enum EntryType implements Choice {
    CROSSPOST("Cross-post"),
    MILESTONE("Milestone"),
    TASK("Task"),
    EVENT("Event");

    private final String label;

    EntryType(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }
}
