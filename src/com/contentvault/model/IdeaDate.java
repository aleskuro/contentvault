package com.contentvault.model;

import java.time.LocalDate;

/** The dates an idea can be searched by. */
public enum IdeaDate implements Choice {
    ADDED("Date added"),
    DUE("Due date"),
    PUBLICATION("Publication date");

    private final String label;

    IdeaDate(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }

    /** This date for an idea, or null when it has none. */
    public LocalDate of(Idea idea) {
        return switch (this) {
            case ADDED -> idea.getCreatedAt().toLocalDate();
            case DUE -> idea.getDueDate();
            case PUBLICATION -> idea.getPublishDate();
        };
    }
}
