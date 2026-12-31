package com.contentvault.model;

/** What a member may do in a workspace. Owners are the administrators. */
public enum Role implements Choice {
    OWNER("Owner"),
    EDITOR("Editor"),
    VIEWER("Viewer");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }

    public boolean canEdit() {
        return this != VIEWER;
    }
}
