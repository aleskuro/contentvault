package com.contentvault.model;

/** The three kinds of record that can be archived or put in the trash. */
public enum ItemKind implements Choice {
    IDEA("Idea"),
    RESOURCE("Resource"),
    RESEARCH("Research");

    private final String label;

    ItemKind(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }
}
