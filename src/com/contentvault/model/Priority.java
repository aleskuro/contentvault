package com.contentvault.model;

/** How urgent an idea is, from lowest to highest. */
public enum Priority implements Choice {
    NONE("No priority"),
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    URGENT("Urgent");

    private final String label;

    Priority(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }

    public boolean isHigh() {
        return this == HIGH || this == URGENT;
    }
}
