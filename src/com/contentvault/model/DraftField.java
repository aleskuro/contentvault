package com.contentvault.model;

/** Parts of an idea whose versions can be saved. */
public enum DraftField implements Choice {
    SCRIPT("Script"),
    OUTLINE("Outline"),
    CAPTION("Caption"),
    HOOK("Hook");

    private final String label;

    DraftField(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }
}
