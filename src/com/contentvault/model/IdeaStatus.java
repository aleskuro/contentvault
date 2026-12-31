package com.contentvault.model;

/** The eight stages an idea moves through, in order. */
public enum IdeaStatus implements Choice {
    INBOX("Inbox"),
    BACKLOG("Backlog"),
    RESEARCHING("Researching"),
    DEVELOPING("Developing"),
    READY("Ready"),
    IN_PRODUCTION("In Production"),
    PUBLISHED("Published"),
    ARCHIVED("Archived");

    private final String label;

    IdeaStatus(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }

    /** True while the idea still needs work. */
    public boolean isOpen() {
        return this != PUBLISHED && this != ARCHIVED;
    }
}
